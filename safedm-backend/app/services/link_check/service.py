"""Vérification de lien : réputation (plusieurs sources) + inspection de la page, puis un verdict honnête.

Règles de décision :
- une source fiable qui dit « dangereux » suffit ;
- « Aucun signal » exige au moins deux sources qui ont répondu ET une page lue sans piège ;
- sinon « Je ne peux pas confirmer » : on ne conclut jamais « sûr » faute de données.
"""

from __future__ import annotations

import logging
import threading
import time
from concurrent.futures import ThreadPoolExecutor
from datetime import UTC, datetime
from urllib.parse import urlsplit

from sqlalchemy.orm import Session

from app.core.config import Settings, get_settings
from app.repositories.threat_repository import ThreatRepository
from app.schemas.link_check import (
    LinkCheckResponse,
    LinkReason,
    LinkSource,
    LinkVerdict,
    SourceStatus,
)
from app.services.link_check import net_guard, page_inspector, providers
from app.services.virustotal_service import VirusTotalService

logger = logging.getLogger(__name__)

_cache: dict[str, tuple[float, LinkCheckResponse]] = {}
_cache_lock = threading.Lock()

HEADLINES = {
    LinkVerdict.DANGEROUS: "Ne l'ouvrez pas : ce lien est dangereux.",
    LinkVerdict.SUSPICIOUS: "Ce lien est suspect. Restez prudent.",
    LinkVerdict.NO_SIGNAL: "Aucun piège repéré, mais ce n'est pas une garantie.",
    LinkVerdict.UNKNOWN: "Je ne peux pas confirmer ce lien.",
}


def reset_cache_for_tests() -> None:
    with _cache_lock:
        _cache.clear()


def cache_key(url: str) -> str:
    """Le nom du site ignore la casse, pas le reste : « bit.ly/AbC » et « bit.ly/abc » sont deux liens différents."""
    parts = urlsplit(url)
    return parts._replace(scheme=parts.scheme.lower(), netloc=parts.netloc.lower(), fragment="").geturl().rstrip("/")


def decide(sources: list[LinkSource], findings: list[page_inspector.Finding], page_ok: bool) -> tuple[LinkVerdict, int]:
    """Fusion pure (testable sans réseau). Renvoie (verdict, confiance 0-100)."""
    answered = [s for s in sources if s.status != SourceStatus.UNAVAILABLE]
    malicious = [s for s in answered if s.status == SourceStatus.MALICIOUS]
    suspicious = [s for s in answered if s.status == SourceStatus.SUSPICIOUS]
    page_score = min(100, sum(f.weight for f in findings))

    if malicious:
        return LinkVerdict.DANGEROUS, min(99, 80 + 10 * len(malicious))
    if page_score >= 60:
        return LinkVerdict.DANGEROUS, 70
    if suspicious or page_score >= 30:
        return LinkVerdict.SUSPICIOUS, min(90, 50 + 15 * len(suspicious) + page_score // 4)
    clean = [s for s in answered if s.status == SourceStatus.CLEAN]
    if len(clean) >= 2 and page_ok:
        return LinkVerdict.NO_SIGNAL, min(85, 45 + 10 * len(clean))
    return LinkVerdict.UNKNOWN, 20 + 10 * len(clean)


def _is_internal(host: str) -> bool:
    if not host or "." not in host.strip("[]") and ":" not in host:
        return True
    if host.endswith((".local", ".internal", ".localhost", ".lan", ".home")):
        return True
    try:
        return not net_guard.is_public_ip(host.strip("[]")) if net_guard._looks_like_ip(host) else False  # noqa: SLF001
    except ValueError:
        return False


class LinkCheckService:
    def __init__(self, db: Session, settings: Settings | None = None, vt: VirusTotalService | None = None):
        self.settings = settings or get_settings()
        self.threats = ThreatRepository(db)
        self.vt = vt or VirusTotalService(self.settings)

    def check(self, url: str) -> LinkCheckResponse:
        key = cache_key(url)
        ttl = self.settings.link_check_cache_seconds
        with _cache_lock:
            hit = _cache.get(key)
            if hit and time.monotonic() - hit[0] < ttl:
                return hit[1]
        response = self._check(url)
        with _cache_lock:
            _cache[key] = (time.monotonic(), response)
            if len(_cache) > 2000:
                _cache.pop(next(iter(_cache)))
        return response

    def _check(self, url: str) -> LinkCheckResponse:
        s = self.settings
        host = (urlsplit(url).hostname or "").lower()
        if _is_internal(host):
            # Jamais envoyé à une source externe : une adresse interne n'a pas de réputation publique.
            return LinkCheckResponse(
                url=url, verdict=LinkVerdict.UNKNOWN, confidence=10, headline=HEADLINES[LinkVerdict.UNKNOWN],
                reasons=[LinkReason(code="INTERNAL", title="Adresse non publique",
                                    detail="Ce lien vise un appareil ou un réseau privé, pas un site public : il ne peut pas être vérifié en ligne.")],
                sources=[], page_inspected=False, checked_at=datetime.now(UTC),
            )
        with ThreadPoolExecutor(max_workers=7) as pool:
            f_sources = [
                pool.submit(providers.community, self.threats, url),
                pool.submit(providers.virustotal, self.vt, url),
                pool.submit(providers.safe_browsing, s, url),
                pool.submit(providers.urlhaus, s, url),
                pool.submit(providers.openphish_feed.lookup, s, url),
            ]
            f_age = pool.submit(providers.domain_age_days, host)
            f_page = pool.submit(self._inspect, url) if s.link_check_page_inspection else None
            sources = [r for r in (f.result() for f in f_sources) if r is not None]
            age = f_age.result()
            page_findings, final_url, page_ok = f_page.result() if f_page else ([], None, False)

        findings = list(page_findings)
        if age is not None and age < 30:
            findings.append(page_inspector.Finding("NEW_DOMAIN", 30, "Site créé très récemment", f"Le nom de domaine a {age} jour{'s' if age > 1 else ''} : les arnaques changent souvent d'adresse."))
        verdict, confidence = decide(sources, findings, page_ok)

        reasons = [LinkReason(code="SOURCE", title=f"{x.name} le signale", detail=x.detail or "", weight=100)
                   for x in sources if x.status == SourceStatus.MALICIOUS]
        reasons += [LinkReason(code="SOURCE", title=f"{x.name} s'en méfie", detail=x.detail or "", weight=50)
                    for x in sources if x.status == SourceStatus.SUSPICIOUS]
        reasons += [LinkReason(code=f.code, title=f.title, detail=f.detail, weight=f.weight) for f in findings if f.weight > 0]
        reasons.sort(key=lambda r: -r.weight)
        if verdict == LinkVerdict.UNKNOWN:
            reasons.append(LinkReason(code="UNCONFIRMED", title="Trop peu de sources ont pu répondre",
                                      detail="Ne vous fiez pas à ce lien tant qu'il n'est pas confirmé : passez par l'application officielle."))
        return LinkCheckResponse(
            url=url, final_url=final_url, verdict=verdict, confidence=confidence, headline=HEADLINES[verdict],
            reasons=reasons[:8], sources=sources, page_inspected=page_ok, checked_at=datetime.now(UTC),
        )

    @staticmethod
    def _inspect(url: str):
        try:
            page = net_guard.fetch(url)
        except net_guard.BlockedTarget as exc:
            logger.info("link_check page blocked: %s", exc)
            return [], None, False
        except Exception:
            logger.info("link_check page unreachable")
            return [], None, False
        return page_inspector.inspect_page(url, page), page.final_url, True
