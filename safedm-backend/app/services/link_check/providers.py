"""Sources de réputation d'un lien. Chacune répond MALICIOUS / SUSPICIOUS / CLEAN ou UNAVAILABLE."""

from __future__ import annotations

import logging
import threading
import time
from datetime import UTC, datetime
from urllib.parse import urlsplit

import httpx

from app.core.config import Settings
from app.models.enums import ThreatSeverity, VirusTotalResult
from app.schemas.link_check import LinkSource, SourceStatus
from app.services.link_check.brands import registrable

logger = logging.getLogger(__name__)
_TIMEOUT = 5.0


def _unavailable(name: str, why: str) -> LinkSource:
    return LinkSource(name=name, status=SourceStatus.UNAVAILABLE, detail=why)


def community(threats, url: str) -> LinkSource:
    try:
        match = threats.find_by_url(url)
    except Exception:
        logger.exception("community lookup failed")
        return _unavailable("Communauté SafeDM", "indisponible")
    if match.matched and match.severity in (ThreatSeverity.HIGH, ThreatSeverity.CRITICAL):
        return LinkSource(name="Communauté SafeDM", status=SourceStatus.MALICIOUS, detail=f"signalé {match.report_count} fois")
    if match.matched:
        return LinkSource(name="Communauté SafeDM", status=SourceStatus.SUSPICIOUS, detail=f"signalé {match.report_count} fois")
    return LinkSource(name="Communauté SafeDM", status=SourceStatus.CLEAN, detail="jamais signalé")


def virustotal(vt, url: str) -> LinkSource:
    result = vt.scan_url(url)
    if not result.available:
        return _unavailable("VirusTotal", result.error or "indisponible")
    if result.result == VirusTotalResult.MALICIOUS:
        return LinkSource(name="VirusTotal", status=SourceStatus.MALICIOUS, detail=f"{result.malicious_count} moteurs")
    if result.result == VirusTotalResult.SUSPICIOUS:
        return LinkSource(name="VirusTotal", status=SourceStatus.SUSPICIOUS, detail=f"{result.suspicious_count} moteurs")
    if result.result == VirusTotalResult.CLEAN:
        return LinkSource(name="VirusTotal", status=SourceStatus.CLEAN, detail=f"{result.harmless_count} moteurs")
    return _unavailable("VirusTotal", "lien jamais analysé")


def safe_browsing(settings: Settings, url: str, client: httpx.Client | None = None) -> LinkSource:
    name = "Google Safe Browsing"
    if not settings.safe_browsing_api_key:
        return _unavailable(name, "non configuré")
    body = {
        "client": {"clientId": "safedm", "clientVersion": "1.0"},
        "threatInfo": {
            "threatTypes": ["MALWARE", "SOCIAL_ENGINEERING", "UNWANTED_SOFTWARE", "POTENTIALLY_HARMFUL_APPLICATION"],
            "platformTypes": ["ANY_PLATFORM"],
            "threatEntryTypes": ["URL"],
            "threatEntries": [{"url": url}],
        },
    }
    try:
        c = client or httpx.Client(timeout=_TIMEOUT)
        r = c.post("https://safebrowsing.googleapis.com/v4/threatMatches:find", params={"key": settings.safe_browsing_api_key}, json=body)
        if r.status_code != 200:
            return _unavailable(name, f"HTTP {r.status_code}")
        matches = r.json().get("matches") or []
        if matches:
            return LinkSource(name=name, status=SourceStatus.MALICIOUS, detail=matches[0].get("threatType"))
        return LinkSource(name=name, status=SourceStatus.CLEAN)
    except httpx.HTTPError:
        return _unavailable(name, "réseau")


def urlhaus(settings: Settings, url: str, client: httpx.Client | None = None) -> LinkSource:
    name = "URLhaus"
    if not settings.urlhaus_auth_key:
        return _unavailable(name, "non configuré")
    try:
        c = client or httpx.Client(timeout=_TIMEOUT)
        r = c.post("https://urlhaus-api.abuse.ch/v1/url/", data={"url": url}, headers={"Auth-Key": settings.urlhaus_auth_key})
        if r.status_code != 200:
            return _unavailable(name, f"HTTP {r.status_code}")
        data = r.json()
        if data.get("query_status") == "ok":
            if data.get("url_status") == "online" or data.get("threat"):
                return LinkSource(name=name, status=SourceStatus.MALICIOUS, detail=data.get("threat") or "logiciel malveillant")
            return LinkSource(name=name, status=SourceStatus.SUSPICIOUS, detail="déjà listé, désormais hors ligne")
        return LinkSource(name=name, status=SourceStatus.CLEAN)
    except (httpx.HTTPError, ValueError):
        return _unavailable(name, "réseau")


class _Feed:
    """Liste OpenPhish (adresses de phishing actives), gardée en mémoire une heure."""

    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._urls: set[str] = set()
        self._hosts: set[str] = set()
        self._loaded = 0.0

    def lookup(self, settings: Settings, url: str, client: httpx.Client | None = None) -> LinkSource | None:
        name = "OpenPhish"
        with self._lock:
            if time.monotonic() - self._loaded > 3600:
                try:
                    c = client or httpx.Client(timeout=_TIMEOUT)
                    r = c.get(settings.openphish_feed_url)
                    if r.status_code == 200:
                        lines = {ln.strip() for ln in r.text.splitlines() if ln.strip()}
                        self._urls = {u.rstrip("/").lower() for u in lines}
                        self._hosts = {(urlsplit(u).hostname or "").lower() for u in lines}
                        self._loaded = time.monotonic()
                except httpx.HTTPError:
                    pass
            if not self._loaded:
                return _unavailable(name, "liste indisponible")
            if url.rstrip("/").lower() in self._urls:
                return LinkSource(name=name, status=SourceStatus.MALICIOUS, detail="page de phishing active")
            host = (urlsplit(url).hostname or "").lower()
            if host in self._hosts:
                return LinkSource(name=name, status=SourceStatus.SUSPICIOUS, detail="ce site héberge du phishing")
            return LinkSource(name=name, status=SourceStatus.CLEAN)


openphish_feed = _Feed()


def domain_age_days(host: str, client: httpx.Client | None = None) -> int | None:
    """Âge du nom de domaine d'après RDAP, ou None si inconnu. Un domaine de quelques jours est suspect."""
    try:
        c = client or httpx.Client(timeout=_TIMEOUT, follow_redirects=True)
        r = c.get(f"https://rdap.org/domain/{registrable(host)}")
        if r.status_code != 200:
            return None
        for event in r.json().get("events", []):
            if event.get("eventAction") == "registration":
                created = datetime.fromisoformat(event["eventDate"].replace("Z", "+00:00"))
                return max(0, (datetime.now(UTC) - created).days)
    except (httpx.HTTPError, ValueError, KeyError):
        return None
    return None
