"""Prépare le jeu d'entraînement du modèle de texte à partir de sources publiques sous licence CC BY 4.0.

    git clone --depth 1 https://github.com/asaphfelix03-beep/sikaguard SRC/sikaguard
    git clone --depth 1 https://huggingface.co/datasets/kadian-arch/stop-arnaque-237 SRC/stop237
    python scripts/build_text_dataset.py --src SRC --out data/text_model        # exige pandas et pyarrow

Sources (à citer) : sikaguard (O. A. Felix), qui reprend le jeu smishing d'Agarwal et al. (ACM IMC 2025) et
88milSMS (Panckhurst et al., 2014) ; Stop Arnaque 237 (doi:10.5281/zenodo.25572674).

Écrit `train/` et `eval/` (un fichier par jeu de contrôle, jamais utilisé pour l'entraînement ni pour le seuil).
Les découpages d'origine sont gardés : les variantes d'une même arnaque ne sont jamais des deux côtés.

Ces sources ont des biais que le modèle apprendrait à la place des arnaques ; on les corrige ici :
- les marqueurs d'anonymisation (`<TEL>`, `[NAME]`, `hxxp`, `[.]`) deviennent des valeurs plausibles ;
- les messages d'Afrique sont minoritaires alors que l'app leur est destinée : ils sont répétés avec des variantes
  (accents retirés, minuscules, majuscules, abréviations), gardées ensemble grâce au champ `group` ;
- presque seules les arnaques contiennent un lien : des liens ordinaires sont ajoutés à des messages normaux,
  et le lien est retiré d'une partie des arnaques.
"""

from __future__ import annotations

import argparse
import json
import random
import re
import unicodedata
from pathlib import Path

NAMES = ["Kossi", "Ama", "Koffi", "Afi", "Yao", "Essi", "Aminata", "Moussa", "Mensah", "Fatou", "Jean", "Marie", "Kodjo", "Akouvi"]
SCAM_URLS = ["http://verif-client.com/{r}", "https://{r}.top", "http://{r}-gain.xyz/a", "bit.ly/{r}", "https://espace-{r}.info/login", "{r}-mobile.net"]
PLAIN_URLS = [
    "https://youtu.be/{r}", "https://www.facebook.com/share/{r}", "https://meet.google.com/{r}", "https://maps.app.goo.gl/{r}",
    "https://www.icilome.com/{r}", "https://chat.whatsapp.com/{r}", "https://docs.google.com/document/{r}", "www.republicoftogo.com/{r}",
    "https://vm.tiktok.com/{r}", "https://fr.wikipedia.org/wiki/{r}", "https://drive.google.com/file/{r}",
]
LETTERS = "abcdefghijklmnopqrstuvwxyz"


def _word(rng: random.Random) -> str:
    return "".join(rng.choice(LETTERS) for _ in range(rng.randint(4, 8)))


def _digits(rng: random.Random, n: int) -> str:
    return "".join(rng.choice("0123456789") for _ in range(n))


def fill(text: str, scam: bool, rng: random.Random) -> str:
    """Remplace les marqueurs par des valeurs de même forme dans les deux classes."""
    text = re.sub(r"hxxp", "http", text, flags=re.IGNORECASE).replace("[.]", ".")
    values = {
        "NOM": lambda: rng.choice(NAMES), "NAME": lambda: rng.choice(NAMES),
        "TEL": lambda: rng.choice(["9", "7"]) + _digits(rng, 7), "NUMBER": lambda: rng.choice(["9", "7"]) + _digits(rng, 7),
        "REF": lambda: _digits(rng, 10), "TXN_ID": lambda: _digits(rng, 10), "ID": lambda: _digits(rng, 8), "ACCOUNT": lambda: _digits(rng, 10),
        "CODE": lambda: _digits(rng, rng.choice([4, 6])), "CREDENTIAL": lambda: _digits(rng, 4),
        "EMAIL": lambda: f"{_word(rng)}@gmail.com",
        "URL": lambda: rng.choice(SCAM_URLS if scam else PLAIN_URLS).format(r=_word(rng)),
    }
    return re.sub(r"[<\[]([A-Z_]+)[>\]]", lambda m: values.get(m[1], lambda: "")(), text).strip()


URL = re.compile(r"\s*(?:https?://|www\.|bit\.ly/)\S+", re.IGNORECASE)


def debias(text: str, scam: bool, rng: random.Random) -> str:
    if scam:
        return URL.sub("", text).strip() if rng.random() < 0.4 else text
    if URL.search(text) or rng.random() > 0.25:
        return text
    url = rng.choice(PLAIN_URLS).format(r=_word(rng))
    return f"{text} {url}" if rng.random() < 0.7 else f"{url} {text}"


SHORT = [("bonjour", "bjr"), ("s'il vous plait", "svp"), ("s'il te plait", "stp"), ("vous", "vs"), ("pour", "pr"), ("numéro", "num")]


def variant(text: str, i: int, rng: random.Random) -> str:
    """Même message, écrit comme on l'écrit vraiment sur un téléphone. i = 0 : inchangé."""
    if i == 0:
        return text
    if i % 2:
        text = "".join(c for c in unicodedata.normalize("NFD", text) if unicodedata.category(c) != "Mn")
    style = rng.random()
    if style < 0.3:
        return text.lower()
    if style < 0.45:
        return text.upper()
    if style < 0.7:
        for long, short in SHORT:
            text = re.sub(rf"\b{long}\b", short, text, flags=re.IGNORECASE)
    return text


AFRICA = {"TG", "BJ", "CI", "SN", "BF", "CM", "ML", "NE", "GN", "GA", "CG", "CD"}


def main() -> None:
    import pandas as pd

    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--src", type=Path, required=True)
    ap.add_argument("--out", type=Path, required=True)
    args = ap.parse_args()
    rng = random.Random(7)

    sika = pd.read_csv(args.src / "sikaguard/data/processed/dataset.csv")
    cameroon = {s: pd.read_parquet(args.src / f"stop237/data/{s}.parquet") for s in ("train", "test")}

    def rows(frame, positive: str, *, train: bool, copies=lambda row: 1) -> list[dict]:
        out = []
        for n, row in enumerate(frame.itertuples()):
            scam = row.label == positive
            for i in range(copies(row)):
                filled = fill(str(row.text), scam, rng)
                filled = variant(debias(filled, scam, rng), i, rng) if train else filled
                if len(filled) >= 10:
                    out.append({"message": filled, "label": "malicious" if scam else "legitimate", "group": f"{positive}-{n}"})
        return out

    files = {
        "train/sikaguard": rows(sika[sika.split == "train"], "arnaque", train=True, copies=lambda r: 4 if r.pays in AFRICA else 1),
        "train/stop237": rows(cameroon["train"], "scam", train=True, copies=lambda r: 4),
        "eval/sikaguard_test": rows(sika[sika.split == "test"], "arnaque", train=False),
        "eval/stop237_test": rows(cameroon["test"], "scam", train=False),
        "eval/sikaguard_afrique": rows(pd.read_csv(args.src / "sikaguard/data/eval/afrique_reel.csv"), "arnaque", train=False),
        "eval/88milsms_normaux": rows(pd.read_csv(args.src / "sikaguard/data/eval/88milsms_eval.csv"), "arnaque", train=False),
    }
    for name, items in files.items():
        path = args.out / f"{name}.jsonl"
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text("".join(json.dumps(i, ensure_ascii=False) + "\n" for i in items), encoding="utf-8")
        scams = sum(i["label"] == "malicious" for i in items)
        print(f"{name:26} {scams:5} arnaques {len(items) - scams:5} légitimes")


if __name__ == "__main__":
    main()
