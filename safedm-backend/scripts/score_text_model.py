"""Note chaque message des jeux de contrôle avec un modèle exporté, pour mesurer le moteur complet de l'app.

    python scripts/score_text_model.py --model artifacts/text_model/v1 --eval data/text_model/eval --out /tmp/scores
    SAFEDM_EVAL_DIR=/tmp/scores ./gradlew :core:data:testDebugUnitTest --tests '*TextModelBenchmark*' -i   # safedm-android
"""

import argparse
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from app.ml.text_tokenizer import tokenize  # noqa: E402


def main() -> None:
    import numpy as np
    import tensorflow as tf

    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    for name in ("--model", "--eval", "--out"):
        ap.add_argument(name, type=Path, required=True)
    args = ap.parse_args()

    validation = json.loads((args.model / "model_card.json").read_text(encoding="utf-8"))["validation"]
    interpreter = tf.lite.Interpreter(model_path=str(args.model / "safedm_text.tflite"))
    interpreter.allocate_tensors()
    inp, out = interpreter.get_input_details()[0]["index"], interpreter.get_output_details()[0]["index"]
    args.out.mkdir(parents=True, exist_ok=True)
    for file in sorted(args.eval.glob("*.jsonl")):
        lines = []
        for line in file.read_text(encoding="utf-8").splitlines():
            row = json.loads(line)
            interpreter.set_tensor(inp, np.array([tokenize(row["message"])], dtype=np.int32))
            interpreter.invoke()
            row |= {"p": float(interpreter.get_tensor(out)[0][0]), "thr": validation["threshold"], "alert": validation["alert_threshold"]}
            lines.append(json.dumps(row, ensure_ascii=False))
        (args.out / file.name).write_text("\n".join(lines) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
