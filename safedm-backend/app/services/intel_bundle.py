"""Paquets de détection signés (« SafeDM Intelligence Updates »).

Un paquet est un document JSON (listes de domaines dangereux, marques et domaines officiels,
règles de phrases, quiz). Il est signé tel quel, octet par octet, en ECDSA P-256 / SHA-256 :
l'app vérifie la signature sur les octets téléchargés *avant* de les lire, puis contrôle que
la version du paquet est strictement plus récente que celle qu'elle a déjà installée.

Le manifeste (`latest.json`) n'est qu'un index : version, taille, SHA-256 et signature. Il
n'est pas une source de confiance ; tout ce qui compte est dans le paquet signé.
"""

from __future__ import annotations

import base64
import hashlib
import json
import os
import re
import tempfile
from datetime import UTC, datetime
from pathlib import Path
from typing import Any

from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec

SCHEMA = 1
MAX_BUNDLE_BYTES = 2 * 1024 * 1024
SIGNAL_TYPES = {
    "SECRET_CODE_REQUEST", "USSD_TRANSFER", "MONEY_REQUEST", "ADVANCE_FEE", "ACCOUNT_THREAT",
    "CREDENTIALS", "PRIZE", "JOB_OFFER", "INVESTMENT", "NEW_NUMBER", "FAMILY_EMERGENCY",
    "AUTHORITY_CLAIM", "URGENCY", "SERVICE_LURE",
}
DOMAIN_RE = re.compile(r"^(?=.{4,253}$)([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+[a-z]{2,63}$")
# Domaines qu'un paquet ne doit jamais bloquer : une erreur ici casserait le téléphone de tout le monde.
NEVER_BLOCK = {
    "google.com", "youtube.com", "whatsapp.com", "wa.me", "facebook.com", "gouv.tg", "togocom.tg",
    "moov-africa.tg", "yas.tg", "wikipedia.org", "apple.com", "microsoft.com",
}


class IntelBundleError(ValueError):
    pass


def _load_private_key(pem_b64: str) -> ec.EllipticCurvePrivateKey:
    if not pem_b64:
        raise IntelBundleError("intel_signing_key_pem_b64 n'est pas configurée")
    key = serialization.load_pem_private_key(base64.b64decode(pem_b64), password=None)
    if not isinstance(key, ec.EllipticCurvePrivateKey) or not isinstance(key.curve, ec.SECP256R1):
        raise IntelBundleError("La clé de signature doit être ECDSA P-256")
    return key


def public_key_spki_b64(pem_b64: str) -> str:
    """Clé publique au format SPKI DER en base64 : la valeur à embarquer dans l'app."""
    der = _load_private_key(pem_b64).public_key().public_bytes(
        serialization.Encoding.DER, serialization.PublicFormat.SubjectPublicKeyInfo
    )
    return base64.b64encode(der).decode()


def validate_content(content: dict[str, Any]) -> None:
    """Refuse un contenu qui ferait plus de mal que de bien (mêmes règles que l'app)."""
    domains = content.get("blocked_domains", [])
    if not isinstance(domains, list) or len(domains) > 50_000:
        raise IntelBundleError("blocked_domains invalide")
    for domain in domains:
        if not isinstance(domain, str) or not DOMAIN_RE.match(domain):
            raise IntelBundleError(f"Domaine invalide : {domain!r}")
        if domain in NEVER_BLOCK or any(domain.endswith("." + safe) for safe in NEVER_BLOCK):
            raise IntelBundleError(f"Domaine protégé, jamais bloqué : {domain}")
    for brand in content.get("brands", []):
        if not brand.get("name") or not brand.get("domains"):
            raise IntelBundleError("Une marque a besoin d'un nom et d'au moins un domaine officiel")
        for domain in brand["domains"]:
            if not DOMAIN_RE.match(domain):
                raise IntelBundleError(f"Domaine officiel invalide : {domain!r}")
            if domain in domains:
                raise IntelBundleError(f"{domain} est à la fois officiel et bloqué")
    for rule in content.get("phrases", []):
        if rule.get("type") not in SIGNAL_TYPES:
            raise IntelBundleError(f"Type de règle inconnu : {rule.get('type')!r}")
        weight = rule.get("weight")
        if not isinstance(weight, int) or not 1 <= weight <= 40:
            raise IntelBundleError("Le poids d'une règle va de 1 à 40")
        pattern = rule.get("pattern", "")
        if not isinstance(pattern, str) or not 3 <= len(pattern) <= 200:
            raise IntelBundleError("Motif de règle invalide")
        try:
            re.compile(pattern)
        except re.error as exc:
            raise IntelBundleError(f"Motif illisible : {pattern!r}") from exc
    for question in content.get("quiz", []):
        choices = question.get("choices", [])
        if not question.get("id") or not question.get("prompt") or len(choices) < 2:
            raise IntelBundleError("Question de quiz incomplète")
        if sum(1 for c in choices if c.get("correct")) != 1:
            raise IntelBundleError(f"La question {question.get('id')} doit avoir une seule bonne réponse")


def build_bundle(content: dict[str, Any], *, version: int, min_app_version: int = 1) -> bytes:
    validate_content(content)
    document = {
        "schema": SCHEMA,
        "version": version,
        "issued_at": datetime.now(UTC).isoformat().replace("+00:00", "Z"),
        "min_app_version": min_app_version,
        "blocked_domains": sorted(set(content.get("blocked_domains", []))),
        "brands": content.get("brands", []),
        "phrases": content.get("phrases", []),
        "quiz": content.get("quiz", []),
    }
    data = json.dumps(document, ensure_ascii=False, sort_keys=True, separators=(",", ":")).encode()
    if len(data) > MAX_BUNDLE_BYTES:
        raise IntelBundleError("Paquet trop gros")
    return data


def sign(data: bytes, pem_b64: str) -> str:
    """Signature DER ECDSA P-256 / SHA-256 en base64 (format lu par java.security.Signature)."""
    return base64.b64encode(_load_private_key(pem_b64).sign(data, ec.ECDSA(hashes.SHA256()))).decode()


def _atomic_write(path: Path, data: bytes) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    fd, temporary = tempfile.mkstemp(prefix=".intel-", dir=path.parent)
    try:
        with os.fdopen(fd, "wb") as handle:
            handle.write(data)
            handle.flush()
            os.fsync(handle.fileno())
        os.replace(temporary, path)
    finally:
        if os.path.exists(temporary):
            os.unlink(temporary)


def publish(content: dict[str, Any], *, directory: Path, pem_b64: str, min_app_version: int = 1) -> dict[str, Any]:
    """Construit, signe et publie la version suivante. Les versions ne reculent jamais."""
    current = read_manifest(directory)
    version = (current["version"] + 1) if current else 1
    data = build_bundle(content, version=version, min_app_version=min_app_version)
    manifest = {
        "schema": SCHEMA,
        "version": version,
        "size": len(data),
        "sha256": hashlib.sha256(data).hexdigest(),
        "signature": sign(data, pem_b64),
        "min_app_version": min_app_version,
    }
    _atomic_write(directory / "bundles" / f"{version}.json", data)
    _atomic_write(directory / "latest.json", json.dumps(manifest, indent=2).encode())
    return manifest


def read_manifest(directory: Path) -> dict[str, Any] | None:
    try:
        manifest = json.loads((directory / "latest.json").read_text(encoding="utf-8"))
    except (FileNotFoundError, json.JSONDecodeError):
        return None
    return manifest if isinstance(manifest, dict) and isinstance(manifest.get("version"), int) else None


def bundle_path(directory: Path, version: int) -> Path | None:
    path = directory / "bundles" / f"{version}.json"
    return path if path.is_file() else None
