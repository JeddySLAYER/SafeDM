import json

import pytest
from fastapi import HTTPException

from app.services.security_rules_service import (
    load_manifest,
    remove_catalog_entry,
    update_catalog,
    validate_package_name,
    validate_sha256,
    write_manifest,
)


def test_catalog_updates_are_atomic_and_normalized(tmp_path):
    path = tmp_path / "latest.json"
    manifest = {"version": "rules-1.0.0", "official_apps": [], "known_file_hashes": []}
    item = {
        "package_name": "com.example.safedm",
        "name": "SafeDM",
        "certificate_sha256": "a" * 64,
    }

    write_manifest(path, update_catalog(manifest, catalog="official_apps", item=item))

    loaded = load_manifest(path)
    assert loaded["official_apps"] == [item]
    assert loaded["updated_at"].endswith("Z")

    write_manifest(
        path,
        remove_catalog_entry(
            loaded,
            catalog="official_apps",
            identifier="com.example.safedm",
        ),
    )
    assert json.loads(path.read_text(encoding="utf-8"))["official_apps"] == []


def test_catalog_inputs_are_rejected_when_malformed():
    assert validate_sha256("A" * 64) == "a" * 64
    assert validate_package_name("com.example.safedm") == "com.example.safedm"

    with pytest.raises(HTTPException):
        validate_sha256("not-a-hash")
    with pytest.raises(HTTPException):
        validate_package_name("com")
