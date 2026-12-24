"""Entraîne le petit modèle de texte (LiteRT) et l'exporte avec sa fiche et ses vecteurs de référence.

Usage :
    python scripts/train_text_model.py --data data/text_model/train --eval data/text_model/eval --out artifacts/text_model/v1
    # données publiques : scripts/build_text_dataset.py ; vos messages : ajouter leurs fichiers dans train/
    # formats : .csv .tsv .txt (séparateur détecté), .json, .jsonl ; un dossier = tous ses fichiers fusionnés
    # colonnes : message, label  (label : malicious|legitimate, ou 1|0) ; export du dashboard : export.jsonl

Le modèle est volontairement minuscule : n-grammes de caractères hachés → embeddings (16) → moyenne →
dense (32) → probabilité d'arnaque. Poids en float16 (~0,5 Mo). Il vient *en plus* des règles de l'app :
il ne peut qu'aggraver un verdict ou départager un cas « Incertain », jamais déclarer « Sûr ».

Garde-fous :
- refuse d'exporter un modèle « pour de vrai » sans assez de données (500 messages par classe au moins) ;
  `--fixture` produit un modèle de test, marqué comme tel dans sa fiche, à ne jamais distribuer ;
- le seuil est choisi pour tenir ≤ 2 % de faux positifs sur les messages légitimes de validation ;
- le résultat du convertisseur est comparé au modèle d'origine ; un écart trop grand fait échouer l'export.

Exige TensorFlow (non installé avec le backend) : `pip install tensorflow-cpu` dans un environnement séparé.
"""

from __future__ import annotations

import argparse
import csv
import hashlib
import json
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from app.ml.text_tokenizer import BUCKETS, MAX_NGRAMS, TOKENIZER_VERSION, tokenize  # noqa: E402

MIN_PER_CLASS = 500
TARGET_FPR = 0.02
ALERT_FPR = 0.0025
EMBED_DIM = 16
MALICIOUS = {"malicious", "phishing", "scam", "scam_financial", "social_engineering", "1", "true", "arnaque", "dangereux"}
LEGITIMATE = {"legitimate", "benign", "benign_marketing", "safe", "0", "false", "sain", "legitime", "légitime"}


MESSAGE_COLUMNS = ("message", "text", "body", "content", "sms", "texte", "contenu")
LABEL_COLUMNS = ("expected", "label", "class", "target", "category", "etiquette", "étiquette", "classe")


def _first(record: dict, names: tuple[str, ...]) -> str:
    lowered = {str(k).strip().lower(): v for k, v in record.items()}
    for name in names:
        if lowered.get(name) not in (None, ""):
            return str(lowered[name])
    return ""


def _records(path: Path):
    """Lit un fichier ligne par ligne : .jsonl/.ndjson, .json, .csv/.tsv/.txt (séparateur détecté)."""
    suffix = path.suffix.lower()
    if suffix in {".jsonl", ".ndjson"}:
        with path.open(encoding="utf-8-sig") as f:
            for line in f:
                if line.strip():
                    yield json.loads(line)
    elif suffix == ".json":
        raw = json.loads(path.read_text(encoding="utf-8-sig"))
        yield from raw if isinstance(raw, list) else raw.get("items") or raw.get("data") or raw.get("cases") or []
    else:
        with path.open(encoding="utf-8-sig", newline="") as f:
            sample = f.read(8192)
            f.seek(0)
            try:
                dialect = csv.Sniffer().sniff(sample, delimiters=",;\t|")
            except csv.Error:
                dialect = csv.excel
            yield from csv.DictReader(f, dialect=dialect)


def load(path: Path) -> list[tuple[str, int]]:
    """Plusieurs fichiers possibles (dossier ou fichier) ; les doublons exacts sont retirés : ils fausseraient la validation."""
    files = sorted(p for p in path.iterdir() if p.is_file()) if path.is_dir() else [path]
    seen: set[str] = set()
    rows: list[tuple[str, int]] = []
    for file in files:
        for record in _records(file):
            text = _first(record, MESSAGE_COLUMNS).strip()
            label = _first(record, LABEL_COLUMNS).strip().lower()
            if not text:
                continue
            y = 1 if label in MALICIOUS else 0 if label in LEGITIMATE else None
            key = " ".join(text.lower().split())
            if y is not None and key not in seen:
                seen.add(key)
                rows.append((text, y))
    return rows


def dataset_hash(path: Path) -> str:
    digest = hashlib.sha256()
    for file in sorted(p for p in path.iterdir() if p.is_file()) if path.is_dir() else [path]:
        digest.update(file.name.encode())
        digest.update(file.read_bytes())
    return digest.hexdigest()


def groups(path: Path) -> dict[str, str]:
    """Champ facultatif `group` : les variantes d'un même message restent du même côté du découpage."""
    out: dict[str, str] = {}
    for file in sorted(p for p in path.iterdir() if p.is_file()) if path.is_dir() else [path]:
        for record in _records(file):
            if record.get("group"):
                out[_first(record, MESSAGE_COLUMNS).strip()] = str(record["group"])
    return out


def split(rows, seed=7, val=0.2, group_of=None):
    rng = random.Random(seed)
    rows = rows[:]
    rng.shuffle(rows)
    # Stratifié, et un même texte normalisé n'est jamais des deux côtés.
    seen: dict[str, bool] = {}
    train, valid = [], []
    for text, y in rows:
        key = (group_of or {}).get(text) or " ".join(text.lower().split())
        side = seen.setdefault(key, rng.random() < val)
        (valid if side else train).append((text, y))
    return train, valid


def build_model():
    import tensorflow as tf

    class MaskedMean(tf.keras.layers.Layer):
        """Moyenne des embeddings en ignorant le remplissage (identifiant 0)."""

        def call(self, inputs):
            ids, emb = inputs
            mask = tf.cast(tf.not_equal(ids, 0), tf.float32)[..., None]
            return tf.reduce_sum(emb * mask, axis=1) / tf.maximum(tf.reduce_sum(mask, axis=1), 1.0)

    ids = tf.keras.Input(shape=(MAX_NGRAMS,), dtype="int32", name="ngrams")
    emb = tf.keras.layers.Embedding(BUCKETS, EMBED_DIM, name="embed")(ids)
    pooled = MaskedMean()([ids, emb])
    x = tf.keras.layers.Dense(32, activation="relu")(pooled)
    x = tf.keras.layers.Dropout(0.2)(x)
    out = tf.keras.layers.Dense(1, activation="sigmoid", name="scam")(x)
    return tf.keras.Model(ids, out)


def pick_threshold(probs, labels, target=TARGET_FPR):
    """Plus petit seuil dont le taux de faux positifs reste sous TARGET_FPR : le rappel maximal à confiance gardée."""
    legit = sorted(p for p, y in zip(probs, labels) if y == 0)
    if not legit:
        return 0.5
    cutoff = legit[min(len(legit) - 1, int(len(legit) * (1 - target)))]
    return float(min(0.999, max(0.5, cutoff + 1e-6)))


def metrics(probs, labels, threshold):
    tp = sum(1 for p, y in zip(probs, labels) if p >= threshold and y == 1)
    fp = sum(1 for p, y in zip(probs, labels) if p >= threshold and y == 0)
    fn = sum(1 for p, y in zip(probs, labels) if p < threshold and y == 1)
    tn = sum(1 for p, y in zip(probs, labels) if p < threshold and y == 0)
    return {
        "threshold": round(threshold, 4), "tp": tp, "fp": fp, "fn": fn, "tn": tn,
        "recall": round(tp / max(tp + fn, 1), 4), "precision": round(tp / max(tp + fp, 1), 4),
        "false_positive_rate": round(fp / max(fp + tn, 1), 4),
    }


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--data", type=Path, required=True)
    ap.add_argument("--out", type=Path, required=True)
    ap.add_argument("--eval", type=Path, help="dossier de jeux de contrôle : mesurés un par un, jamais utilisés pour régler")
    ap.add_argument("--epochs", type=int, default=40)
    ap.add_argument("--batch-size", type=int, default=64)
    ap.add_argument("--fixture", action="store_true", help="modèle de test (peu de données) : jamais à distribuer")
    args = ap.parse_args()

    import numpy as np
    import tensorflow as tf

    rows = load(args.data)
    pos, neg = sum(y for _, y in rows), sum(1 - y for _, y in rows)
    print(f"{len(rows)} messages : {pos} arnaques, {neg} légitimes")
    if not args.fixture and min(pos, neg) < MIN_PER_CLASS:
        print(f"Refusé : il faut au moins {MIN_PER_CLASS} messages par classe (ici {min(pos, neg)}). "
              "Un modèle entraîné sur si peu apprend vos exemples par cœur, pas à reconnaître une arnaque.", file=sys.stderr)
        return 2

    train, valid = split(rows, group_of=groups(args.data))
    if not valid or len({y for _, y in valid}) < 2:
        print("Validation inutilisable (une seule classe).", file=sys.stderr)
        return 2
    to_x = lambda rs: np.array([tokenize(t) for t, _ in rs], dtype=np.int32)  # noqa: E731
    to_y = lambda rs: np.array([y for _, y in rs], dtype=np.float32)  # noqa: E731
    x_va, y_va, y_tr = to_x(valid), to_y(valid), to_y(train)

    def stream():
        # Découpage en lots : le texte est transformé à la volée, la mémoire ne dépend pas de la taille du jeu.
        order = list(range(len(train)))
        while True:
            random.shuffle(order)
            for i in order:
                yield tokenize(train[i][0]), np.float32(train[i][1])

    spec = (tf.TensorSpec((MAX_NGRAMS,), tf.int32), tf.TensorSpec((), tf.float32))
    train_ds = tf.data.Dataset.from_generator(stream, output_signature=spec).batch(args.batch_size).prefetch(2)
    steps = max(1, len(train) // args.batch_size)

    tf.keras.utils.set_random_seed(7)
    model = build_model()
    model.compile(optimizer=tf.keras.optimizers.Adam(3e-3), loss="binary_crossentropy", metrics=[tf.keras.metrics.AUC(name="auc")])
    weights = {0: len(y_tr) / (2 * max(1, (y_tr == 0).sum())), 1: len(y_tr) / (2 * max(1, (y_tr == 1).sum()))}
    model.fit(train_ds, steps_per_epoch=steps, validation_data=(x_va, y_va), epochs=args.epochs, class_weight=weights, verbose=2,
              callbacks=[tf.keras.callbacks.EarlyStopping(monitor="val_loss", patience=5, restore_best_weights=True)])

    probs = model.predict(x_va, verbose=0).ravel().tolist()
    threshold = pick_threshold(probs, y_va.tolist())
    result = metrics(probs, y_va.tolist(), threshold)
    # Second seuil, bien plus strict : au-dessus, l'app peut alerter (« Moyen ») sur l'avis du modèle seul.
    alert_threshold = max(pick_threshold(probs, y_va.tolist(), ALERT_FPR), threshold)
    result["alert_threshold"] = round(alert_threshold, 5)
    result["alert"] = metrics(probs, y_va.tolist(), alert_threshold)
    print("Validation :", json.dumps(result, ensure_ascii=False))

    converter = tf.lite.TFLiteConverter.from_keras_model(model)
    converter.optimizations = [tf.lite.Optimize.DEFAULT]
    converter.target_spec.supported_types = [tf.float16]
    blob = converter.convert()

    interp = tf.lite.Interpreter(model_content=blob)
    interp.allocate_tensors()
    inp, outp = interp.get_input_details()[0], interp.get_output_details()[0]

    def lite(ids):
        interp.set_tensor(inp["index"], np.array([ids], dtype=np.int32))
        interp.invoke()
        return float(interp.get_tensor(outp["index"])[0][0])

    sample = x_va[: min(50, len(x_va))]
    drift = max(abs(lite(s.tolist()) - float(model.predict(s[None], verbose=0)[0][0])) for s in sample)
    print(f"Écart LiteRT / Keras : {drift:.5f} ; taille : {len(blob) / 1024:.0f} Ko")
    if drift > 0.02:
        print("Export refusé : le modèle converti ne se comporte plus comme l'original.", file=sys.stderr)
        return 3

    # Le seuil est choisi sur la validation : seuls ces jeux jamais vus disent ce que vaut vraiment le modèle.
    held_out = {}
    for file in sorted(args.eval.iterdir()) if args.eval else []:
        cases = load(file)
        scores = model.predict(to_x(cases), verbose=0).ravel().tolist()
        truth = [y for _, y in cases]
        held_out[file.stem] = metrics(scores, truth, threshold) | {"alert": metrics(scores, truth, alert_threshold)}
        print(f"Contrôle {file.stem} :", json.dumps(held_out[file.stem]))

    args.out.mkdir(parents=True, exist_ok=True)
    (args.out / "safedm_text.tflite").write_bytes(blob)
    golden = [{"text": t, "ids": tokenize(t), "probability": round(lite(tokenize(t)), 5)} for t, _ in valid[:20]]
    (args.out / "golden.json").write_text(json.dumps(golden, ensure_ascii=False), encoding="utf-8")
    card = {
        "fixture": args.fixture,
        "tokenizer_version": TOKENIZER_VERSION, "buckets": BUCKETS, "max_ngrams": MAX_NGRAMS,
        "samples": {"train": len(train), "validation": len(valid), "malicious": pos, "legitimate": neg},
        "validation": result, "held_out": held_out, "size_bytes": len(blob),
        "sha256": hashlib.sha256(blob).hexdigest(), "dataset_sha256": dataset_hash(args.data),
    }
    (args.out / "model_card.json").write_text(json.dumps(card, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"Écrit dans {args.out}" + (" (MODÈLE DE TEST : ne pas distribuer)" if args.fixture else ""))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
