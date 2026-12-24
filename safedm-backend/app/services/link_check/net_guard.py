"""Récupération de pages sans SSRF.

Le serveur ouvre des adresses choisies par des inconnus : sans garde-fou, quelqu'un lui ferait
lire le réseau interne (métadonnées cloud, base de données…). Ici :
- seuls http/https sur les ports 80/443 ;
- chaque nom est résolu *puis* chaque adresse est contrôlée (privée, locale, réservée → refus) ;
- la connexion se fait sur l'adresse contrôlée (pas de seconde résolution : pas de « DNS rebinding ») ;
- les redirections sont suivies à la main, chacune revalidée ;
- taille et durée bornées, contenu HTML uniquement.
"""

from __future__ import annotations

import ipaddress
import socket
from dataclasses import dataclass, field
from urllib.parse import urljoin, urlsplit

import httpcore
import httpx

ALLOWED_PORTS = {80, 443, None}
MAX_REDIRECTS = 5
MAX_BYTES = 300_000
TIMEOUT_SECONDS = 6.0
USER_AGENT = "Mozilla/5.0 (compatible; SafeDM-LinkCheck/1.0; +https://safedm.app)"


class BlockedTarget(Exception):
    """L'adresse vise un endroit que le serveur ne doit pas ouvrir."""


def is_public_ip(value: str) -> bool:
    try:
        ip = ipaddress.ip_address(value)
    except ValueError:
        return False
    if getattr(ip, "ipv4_mapped", None):
        ip = ip.ipv4_mapped
    return ip.is_global and not ip.is_multicast


def resolve_public(host: str, port: int) -> list[str]:
    """Adresses du nom, toutes publiques ; sinon BlockedTarget (une seule adresse privée suffit à refuser)."""
    try:
        infos = socket.getaddrinfo(host, port, type=socket.SOCK_STREAM)
    except socket.gaierror as exc:
        raise BlockedTarget("Nom de site introuvable") from exc
    addresses = list(dict.fromkeys(info[4][0] for info in infos))
    if not addresses or not all(is_public_ip(a) for a in addresses):
        raise BlockedTarget("Adresse non publique")
    return addresses


class _GuardedBackend(httpcore.SyncBackend):
    """Se connecte à l'adresse déjà contrôlée ; le nom d'origine reste utilisé pour TLS."""

    def connect_tcp(self, host, port, timeout=None, local_address=None, socket_options=None):
        address = resolve_public(host, port)[0]
        return super().connect_tcp(address, port, timeout, local_address, socket_options)


def build_client() -> httpx.Client:
    transport = httpx.HTTPTransport(retries=0)
    transport._pool._network_backend = _GuardedBackend()  # noqa: SLF001 — seul point d'accroche publié par httpcore
    return httpx.Client(
        transport=transport,
        timeout=TIMEOUT_SECONDS,
        follow_redirects=False,
        headers={"User-Agent": USER_AGENT, "Accept": "text/html,application/xhtml+xml;q=0.9,*/*;q=0.5"},
    )


@dataclass
class FetchResult:
    final_url: str
    status: int
    content_type: str
    body: str
    redirects: list[str] = field(default_factory=list)
    truncated: bool = False
    download: bool = False


def check_url_shape(url: str) -> None:
    parts = urlsplit(url)
    if parts.scheme not in ("http", "https") or not parts.hostname:
        raise BlockedTarget("Adresse non prise en charge")
    if parts.port not in ALLOWED_PORTS:
        raise BlockedTarget("Port non autorisé")
    if parts.username or parts.password:
        raise BlockedTarget("Identifiants dans l'adresse")


def fetch(url: str, client: httpx.Client | None = None) -> FetchResult:
    """Suit les redirections (≤ 5) et lit au plus 300 ko de HTML. Lève BlockedTarget ou httpx.HTTPError."""
    own = client is None
    client = client or build_client()
    redirects: list[str] = []
    current = url
    try:
        for _ in range(MAX_REDIRECTS + 1):
            check_url_shape(current)
            host = urlsplit(current).hostname
            if is_public_ip(host or "") is False and _looks_like_ip(host or ""):
                raise BlockedTarget("Adresse non publique")
            with client.stream("GET", current) as response:
                if response.is_redirect and response.headers.get("location"):
                    current = urljoin(current, response.headers["location"])
                    redirects.append(current)
                    continue
                ctype = response.headers.get("content-type", "").split(";")[0].strip().lower()
                disposition = response.headers.get("content-disposition", "").lower()
                if "attachment" in disposition or (ctype and not ctype.startswith(("text/", "application/xhtml"))):
                    return FetchResult(current, response.status_code, ctype, "", redirects, download=True)
                chunks, size, truncated = [], 0, False
                for chunk in response.iter_bytes():
                    size += len(chunk)
                    chunks.append(chunk)
                    if size >= MAX_BYTES:
                        truncated = True
                        break
                body = b"".join(chunks)[:MAX_BYTES].decode(response.encoding or "utf-8", errors="replace")
                return FetchResult(current, response.status_code, ctype, body, redirects, truncated)
        raise BlockedTarget("Trop de redirections")
    finally:
        if own:
            client.close()


def _looks_like_ip(host: str) -> bool:
    try:
        ipaddress.ip_address(host.strip("[]"))
        return True
    except ValueError:
        return False
