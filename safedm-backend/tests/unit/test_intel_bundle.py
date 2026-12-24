import base64
import hashlib
import json

import pytest
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec
from fastapi.testclient import TestClient

from app.core.config import get_settings
from app.services import intel_bundle


@pytest.fixture()
def key_b64():
    pem = ec.generate_private_key(ec.SECP256R1()).private_bytes(
        serialization.Encoding.PEM, serialization.PrivateFormat.PKCS8, serialization.NoEncryption()
    )
    return base64.b64encode(pem).decode()


def _public(key_b64):
    der = base64.b64decode(intel_bundle.public_key_spki_b64(key_b64))
    return serialization.load_der_public_key(der)


def test_publish_signs_exact_bytes_and_versions_increase(tmp_path, key_b64):
    first = intel_bundle.publish({"blocked_domains": ["evil-flooz.com"]}, directory=tmp_path, pem_b64=key_b64)
    second = intel_bundle.publish({"blocked_domains": ["evil-flooz.com"]}, directory=tmp_path, pem_b64=key_b64)
    assert (first["version"], second["version"]) == (1, 2)
    data = (tmp_path / "bundles" / "2.json").read_bytes()
    assert hashlib.sha256(data).hexdigest() == second["sha256"]
    assert len(data) == second["size"]
    _public(key_b64).verify(base64.b64decode(second["signature"]), data, ec.ECDSA(hashes.SHA256()))
    assert json.loads(data)["version"] == 2


@pytest.mark.parametrize(
    "content",
    [
        {"blocked_domains": ["google.com"]},
        {"blocked_domains": ["login.whatsapp.com"]},
        {"blocked_domains": ["not a domain"]},
        {"phrases": [{"type": "PRIZE", "pattern": "(", "weight": 10}]},
        {"phrases": [{"type": "PRIZE", "pattern": "gagne", "weight": 99}]},
        {"phrases": [{"type": "UNKNOWN", "pattern": "gagne", "weight": 10}]},
        {"brands": [{"name": "X", "domains": ["x-bank.com"]}], "blocked_domains": ["x-bank.com"]},
        {"quiz": [{"id": "q", "prompt": "?", "choices": [{"text": "a", "correct": True}, {"text": "b", "correct": True}]}]},
    ],
)
def test_harmful_content_is_refused(tmp_path, key_b64, content):
    with pytest.raises(intel_bundle.IntelBundleError):
        intel_bundle.publish(content, directory=tmp_path, pem_b64=key_b64)
    assert intel_bundle.read_manifest(tmp_path) is None


def test_starter_content_is_valid():
    from pathlib import Path

    intel_bundle.validate_content(json.loads(Path("artifacts/intel/source.json").read_text(encoding="utf-8")))


def test_public_endpoints_need_no_account(tmp_path, key_b64, monkeypatch):
    from app.main import app

    monkeypatch.setattr(get_settings(), "intel_dir", str(tmp_path))
    client = TestClient(app)
    assert client.get("/api/v1/intel/latest").status_code == 404
    manifest = intel_bundle.publish({"blocked_domains": ["evil-flooz.com"]}, directory=tmp_path, pem_b64=key_b64)
    latest = client.get("/api/v1/intel/latest")
    assert latest.status_code == 200 and latest.json()["version"] == manifest["version"]
    bundle = client.get(f"/api/v1/intel/bundles/{manifest['version']}")
    assert bundle.status_code == 200
    assert hashlib.sha256(bundle.content).hexdigest() == manifest["sha256"]
    assert "immutable" in bundle.headers["cache-control"]
    assert client.get("/api/v1/intel/bundles/999").status_code == 404
