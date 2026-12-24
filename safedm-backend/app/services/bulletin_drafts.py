"""Brouillons de bulletins à partir de sources publiques. Jamais publiés automatiquement.

CISA KEV (Known Exploited Vulnerabilities) liste les failles déjà utilisées par des pirates.
On ne garde que ce qui concerne un téléphone de nos utilisateurs, et on le traduit en un
geste concret : « mettez à jour ». Un humain relit, corrige et publie depuis le dashboard.
"""

from __future__ import annotations

from datetime import date
from typing import Any

from app.schemas.bulletin import BulletinWrite

KEV_URL = "https://www.cisa.gov/sites/default/files/feeds/known_exploited_vulnerabilities.json"

# (fournisseur, mot du produit) → nom affiché et geste à faire.
_PHONE_PRODUCTS: list[tuple[str, str, str, str]] = [
    ("google", "android", "Android", "Ouvrez Paramètres → Système → Mise à jour et installez la dernière version."),
    ("google", "chrome", "Google Chrome", "Ouvrez le Play Store et mettez Chrome à jour."),
    ("google", "chromium", "les navigateurs Chrome et Chromium", "Mettez votre navigateur à jour depuis le Play Store."),
    ("meta", "whatsapp", "WhatsApp", "Ouvrez le Play Store et mettez WhatsApp à jour."),
    ("whatsapp", "whatsapp", "WhatsApp", "Ouvrez le Play Store et mettez WhatsApp à jour."),
    ("samsung", "mobile", "les téléphones Samsung", "Ouvrez Paramètres → Mise à jour logicielle et installez la dernière version."),
    ("qualcomm", "", "les puces Qualcomm de nombreux téléphones Android", "Installez la dernière mise à jour système de votre téléphone."),
    ("arm", "mali", "les puces graphiques de nombreux téléphones Android", "Installez la dernière mise à jour système de votre téléphone."),
    ("telegram", "", "Telegram", "Ouvrez le Play Store et mettez Telegram à jour."),
]


def _match(vendor: str, product: str) -> tuple[str, str] | None:
    v, p = vendor.lower(), product.lower()
    for want_vendor, want_product, name, action in _PHONE_PRODUCTS:
        if want_vendor in v and want_product in p:
            return name, action
    return None


def kev_drafts(catalog: dict[str, Any], since: date) -> list[tuple[str, BulletinWrite]]:
    """(identifiant CVE, brouillon) pour chaque faille récente qui touche un téléphone."""
    drafts: list[tuple[str, BulletinWrite]] = []
    for item in catalog.get("vulnerabilities", []):
        try:
            added = date.fromisoformat(item.get("dateAdded", ""))
        except ValueError:
            continue
        if added < since:
            continue
        matched = _match(item.get("vendorProject", ""), item.get("product", ""))
        if matched is None:
            continue
        name, action = matched
        cve = item.get("cveID", "")
        drafts.append(
            (
                cve,
                BulletinWrite(
                    title=f"Faille déjà exploitée dans {name} : mettez à jour"[:120],
                    body=(
                        f"Une faille de sécurité de {name} est déjà utilisée par des pirates ({cve}). "
                        "Elle peut leur permettre de prendre le contrôle de l'application ou du téléphone. "
                        "La mise à jour la corrige : installez-la dès aujourd'hui."
                    ),
                    level="urgent",
                    category="SOFTWARE_UPDATE",
                    action=action,
                    source_name="CISA (États-Unis)",
                    source_url=f"https://nvd.nist.gov/vuln/detail/{cve}" if cve else None,
                ),
            )
        )
    return drafts
