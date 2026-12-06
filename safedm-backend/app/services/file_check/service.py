"""Recherche d'une empreinte de fichier auprès de plusieurs sources. Le fichier ne quitte jamais le téléphone.

Un fichier personnel (photo, document) est inconnu de tous : « jamais vu » n'est donc pas un
signal de danger, mais n'est pas non plus une preuve de sécurité. Même règle que pour les liens :
« Aucun signal » demande deux sources qui répondent, sinon « Impossible de confirmer ».
"""

from __future__ import annotations

import logging
from datetime import UTC, datetime
from pathlib import Path

import httpx

from app.core.config import Settings, get_settings
from app.schemas.file_check import FileCheckResponse
from app.schemas.link_check import LinkReason, LinkSource, LinkVerdict, SourceStatus
from app.services.link_check.service import decide
from app.services.security_rules_service import load_manifest, manifest_path

logger = logging.getLogger(__name__)
_TIMEOUT = 8.0

HEADLINES = {
    LinkVerdict.DANGEROUS: "Ne l'ouvrez pas : ce fichier est connu comme dangereux.",
    LinkVerdict.SUSPICIOUS: "Ce fichier est suspect. Restez prudent.",
    LinkVerdict.NO_SIGNAL: "Aucun piège connu, mais ce n'est pas une garantie.",
    LinkVerdict.UNKNOWN: "Je ne peux pas confirmer ce fichier.",
}


def catalog_source(settings: Settings, sha256: str) -> LinkSource:
    name = "Catalogue SafeDM"
    try:
        manifest = load_manifest(manifest_path(settings.model_patch_manifest_path))
    except Exception:
        return LinkSource(name=name, status=SourceStatus.UNAVAILABLE, detail="indisponible")
    for item in manifest.get("known_file_hashes") or []:
        if str(item.get("sha256", "")).lower() == sha256:
            return LinkSource(name=name, status=SourceStatus.MALICIOUS, detail=item.get("label") or "empreinte connue")
    return LinkSource(name=name, status=SourceStatus.CLEAN, detail="pas dans le catalogue")


def virustotal_file(settings: Settings, sha256: str, client: httpx.Client | None = None) -> LinkSource:
    name = "VirusTotal"
    if not settings.virustotal_api_key:
        return LinkSource(name=name, status=SourceStatus.UNAVAILABLE, detail="non configuré")
    try:
        c = client or httpx.Client(timeout=_TIMEOUT)
        r = c.get(f"{settings.virustotal_base_url.rstrip('/')}/files/{sha256}", headers={"x-apikey": settings.virustotal_api_key})
        if r.status_code == 404:
            return LinkSource(name=name, status=SourceStatus.UNAVAILABLE, detail="fichier jamais analysé")
        if r.status_code != 200:
            return LinkSource(name=name, status=SourceStatus.UNAVAILABLE, detail=f"HTTP {r.status_code}")
        stats = r.json().get("data", {}).get("attributes", {}).get("last_analysis_stats", {})
        malicious, suspicious, harmless = (int(stats.get(k, 0) or 0) for k in ("malicious", "suspicious", "harmless"))
        if malicious >= 3:
            return LinkSource(name=name, status=SourceStatus.MALICIOUS, detail=f"{malicious} moteurs")
        if malicious or suspicious:
            return LinkSource(name=name, status=SourceStatus.SUSPICIOUS, detail=f"{malicious + suspicious} moteur(s) s'en méfient")
        if harmless > 0:
            return LinkSource(name=name, status=SourceStatus.CLEAN, detail=f"{harmless} moteurs")
        return LinkSource(name=name, status=SourceStatus.UNAVAILABLE, detail="pas de verdict")
    except (httpx.HTTPError, ValueError):
        return LinkSource(name=name, status=SourceStatus.UNAVAILABLE, detail="réseau")


def malware_bazaar(settings: Settings, sha256: str, client: httpx.Client | None = None) -> LinkSource:
    name = "MalwareBazaar"
    if not settings.urlhaus_auth_key:  # même clé abuse.ch pour URLhaus et MalwareBazaar
        return LinkSource(name=name, status=SourceStatus.UNAVAILABLE, detail="non configuré")
    try:
        c = client or httpx.Client(timeout=_TIMEOUT)
        r = c.post("https://mb-api.abuse.ch/api/v1/", data={"query": "get_info", "hash": sha256}, headers={"Auth-Key": settings.urlhaus_auth_key})
        if r.status_code != 200:
            return LinkSource(name=name, status=SourceStatus.UNAVAILABLE, detail=f"HTTP {r.status_code}")
        data = r.json()
        if data.get("query_status") == "ok":
            family = (data.get("data") or [{}])[0].get("signature")
            return LinkSource(name=name, status=SourceStatus.MALICIOUS, detail=family or "logiciel malveillant connu")
        return LinkSource(name=name, status=SourceStatus.CLEAN, detail="pas répertorié")
    except (httpx.HTTPError, ValueError):
        return LinkSource(name=name, status=SourceStatus.UNAVAILABLE, detail="réseau")


class FileCheckService:
    def __init__(self, settings: Settings | None = None):
        self.settings = settings or get_settings()

    def check(self, sha256: str) -> FileCheckResponse:
        s = self.settings
        sources = [catalog_source(s, sha256), virustotal_file(s, sha256), malware_bazaar(s, sha256)]
        # La page n'existe pas pour un fichier : seules les sources comptent.
        verdict, confidence = decide(sources, [], page_ok=True)
        reasons = [LinkReason(code="SOURCE", title=f"{x.name} le signale", detail=x.detail or "", weight=100) for x in sources if x.status == SourceStatus.MALICIOUS]
        reasons += [LinkReason(code="SOURCE", title=f"{x.name} s'en méfie", detail=x.detail or "", weight=50) for x in sources if x.status == SourceStatus.SUSPICIOUS]
        if verdict == LinkVerdict.UNKNOWN:
            reasons.append(LinkReason(code="UNCONFIRMED", title="Fichier inconnu des sources",
                                      detail="Un document personnel n'est connu de personne : cela ne veut pas dire qu'il est sûr. Fiez-vous surtout à l'analyse faite sur votre téléphone."))
        return FileCheckResponse(sha256=sha256, verdict=verdict, confidence=confidence, headline=HEADLINES[verdict],
                                 reasons=reasons, sources=sources, checked_at=datetime.now(UTC))
