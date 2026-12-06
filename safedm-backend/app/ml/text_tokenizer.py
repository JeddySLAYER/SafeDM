"""Découpage du texte pour le petit modèle LiteRT — identique côté Python (entraînement) et Kotlin (téléphone).

Le modèle ne lit pas de mots : il lit des *n-grammes de caractères* (3 à 5) projetés par hachage dans
16 384 cases (« hashing trick »). Avantages : pas de vocabulaire à distribuer, une faute volontaire
(« fl0oz », « c0de ») change quelques n-grammes seulement, et le même texte donne les mêmes entiers
partout. Toute modification ici change la version du tokenizer : un modèle entraîné avec l'ancienne
version ne doit plus être chargé (l'app compare `TOKENIZER_VERSION`).

Contrat (à reproduire à l'identique en Kotlin, vérifié par `golden.json`) :
1. normaliser : NFKC, minuscules, chaque chiffre → « 0 », toute suite d'espaces → un seul espace, rognage ;
2. texte = « ␣ » + normalisé + « ␣ » ;
3. pour n = 3, 4, 5 puis position croissante : n-gramme de *points de code* ;
4. id = 1 + (FNV-1a 32 bits des octets UTF-8 du n-gramme) % (BUCKETS − 1) ; 0 est réservé au remplissage ;
5. garder les MAX_NGRAMS premiers, compléter par des 0 jusqu'à MAX_NGRAMS.
"""

from __future__ import annotations

import re
import unicodedata

TOKENIZER_VERSION = 1
BUCKETS = 16_384
MAX_NGRAMS = 512
NGRAM_SIZES = (3, 4, 5)
_SPACES = re.compile(r"\s+")
_DIGIT = re.compile(r"\d")


def normalize(text: str) -> str:
    text = unicodedata.normalize("NFKC", text).lower()
    text = _DIGIT.sub("0", text)
    return _SPACES.sub(" ", text).strip()


def fnv1a32(data: bytes) -> int:
    h = 0x811C9DC5
    for byte in data:
        h ^= byte
        h = (h * 0x01000193) & 0xFFFFFFFF
    return h


def tokenize(text: str) -> list[int]:
    padded = f" {normalize(text)} "
    ids: list[int] = []
    for n in NGRAM_SIZES:
        for i in range(len(padded) - n + 1):
            ids.append(1 + fnv1a32(padded[i : i + n].encode("utf-8")) % (BUCKETS - 1))
            if len(ids) >= MAX_NGRAMS:
                return ids
    return ids + [0] * (MAX_NGRAMS - len(ids))
