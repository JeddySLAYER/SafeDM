"""Signe et publie le paquet de détection suivant.

    SAFEDM_INTEL_SIGNING_KEY_PEM_B64=... python scripts/publish_intel_bundle.py artifacts/intel/source.json

Sans argument --key, la clé est lue dans SAFEDM_INTEL_SIGNING_KEY_PEM_B64 (ou la config).
`--new-key` génère une clé, l'écrit hors du dépôt et affiche la clé publique à mettre dans
l'app (`safedm.intelPublicKey`).
"""

import argparse
import base64
import json
import os
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from cryptography.hazmat.primitives import serialization  # noqa: E402
from cryptography.hazmat.primitives.asymmetric import ec  # noqa: E402

from app.core.config import get_settings  # noqa: E402
from app.services import intel_bundle  # noqa: E402


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("source", nargs="?", help="JSON du contenu (blocked_domains, brands, phrases, quiz)")
    parser.add_argument("--new-key", metavar="PEM_PATH", help="Générer une clé privée à cet emplacement (hors du dépôt)")
    parser.add_argument("--min-app-version", type=int, default=1)
    args = parser.parse_args()

    if args.new_key:
        path = Path(args.new_key)
        if path.exists():
            sys.exit(f"{path} existe déjà : je ne l'écrase pas.")
        pem = ec.generate_private_key(ec.SECP256R1()).private_bytes(
            serialization.Encoding.PEM, serialization.PrivateFormat.PKCS8, serialization.NoEncryption()
        )
        path.write_bytes(pem)
        os.chmod(path, 0o600)
        pem_b64 = base64.b64encode(pem).decode()
        print(f"Clé privée : {path} (à garder secrète, à sauvegarder)")
        print(f"SAFEDM_INTEL_SIGNING_KEY_PEM_B64 : base64 -w0 {path}")
        print(f"Clé publique pour l'app (safedm.intelPublicKey) :\n{intel_bundle.public_key_spki_b64(pem_b64)}")
        return

    if not args.source:
        parser.error("indiquez le fichier de contenu")
    pem_b64 = os.environ.get("SAFEDM_INTEL_SIGNING_KEY_PEM_B64") or get_settings().intel_signing_key_pem_b64
    content = json.loads(Path(args.source).read_text(encoding="utf-8"))
    manifest = intel_bundle.publish(
        content, directory=Path(get_settings().intel_dir), pem_b64=pem_b64, min_app_version=args.min_app_version
    )
    print(f"Publié : version {manifest['version']} ({manifest['size']} octets, sha256 {manifest['sha256'][:12]}…)")


if __name__ == "__main__":
    main()
