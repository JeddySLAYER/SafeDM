"""Marques souvent imitées en Afrique de l'Ouest (miroir de l'app : engine/url/UrlDetector)."""

from __future__ import annotations

import re

BRANDS: dict[str, tuple[tuple[str, ...], tuple[str, ...]]] = {
    "Flooz (Moov Africa)": (("moov-africa.tg", "moov-africa.bj", "moov-africa.ci", "moov.tg"), ("flooz", "moov")),
    "T-Money (Togocom)": (("togocom.tg", "yas.tg", "tmoney.tg"), ("tmoney", "togocom")),
    "MTN MoMo": (("mtn.com", "mtn.bj", "mtn.ci", "mtn.cm", "mtn.ng", "mtn.com.gh"), ("mtn", "momo")),
    "Orange Money": (("orange.com", "orange.ci", "orange.sn", "orange.ml", "orange-money.com"), ("orange",)),
    "Wave": (("wave.com",), ("wave",)),
    "Ecobank": (("ecobank.com",), ("ecobank",)),
    "Orabank": (("orabank.net",), ("orabank",)),
    "WhatsApp": (("whatsapp.com", "whatsapp.net", "wa.me"), ("whatsapp",)),
    "Facebook": (("facebook.com", "fb.com", "messenger.com", "meta.com"), ("facebook",)),
    "Google": (("google.com", "youtube.com", "gmail.com"), ("google", "gmail")),
    "PayPal": (("paypal.com", "paypal.me"), ("paypal",)),
    "Jumia": (("jumia.com", "jumia.ci", "jumia.sn"), ("jumia",)),
    "DHL": (("dhl.com",), ("dhl",)),
    "Apple": (("apple.com", "icloud.com"), ("apple", "icloud")),
}


def registrable(host: str) -> str:
    """Approximation sans liste des suffixes publics : deux derniers labels (trois pour co.xx / com.xx)."""
    labels = host.lower().strip(".").split(".")
    if len(labels) >= 3 and labels[-2] in {"co", "com", "org", "net", "gov", "ac"} and len(labels[-1]) == 2:
        return ".".join(labels[-3:])
    return ".".join(labels[-2:])


def is_official(host: str, brand: str) -> bool:
    domains = BRANDS[brand][0]
    return any(host == d or host.endswith("." + d) for d in domains)


# Marques qui sont aussi des mots courants : « pineapple » ou « microwave » ne les citent pas.
_COMMON_WORDS = {"orange", "wave", "apple"}


def brand_mentioned(text: str) -> str | None:
    """Marque citée dans un nom d'hôte ou un titre de page : mot entier si le nom est court ou courant."""
    low = text.lower()
    tokens = set(re.split(r"[^a-z0-9]+", low))
    if re.fullmatch(r"[a-z0-9-]+(\.[a-z0-9-]+)+", low):  # hôte : sans l'extension (« republicoftogo.com » ≠ Togocom)
        low = low.rsplit(".", 1)[0].replace(".", "").replace("-", "")
    for name, (_, words) in BRANDS.items():
        if any(w in tokens or (len(w) >= 5 and w not in _COMMON_WORDS and w in low) for w in words):
            return name
    return None
