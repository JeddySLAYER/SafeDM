import json
import os
import re
import tempfile
from datetime import UTC, datetime
from pathlib import Path
from typing import Any

from fastapi import HTTPException

SHA256_RE = re.compile(r"^[0-9a-f]{64}$")
PACKAGE_RE = re.compile(r"^[a-zA-Z][a-zA-Z0-9_]*(?:\.[a-zA-Z][a-zA-Z0-9_]*)+$")


def manifest_path(configured_path: str) -> Path:
    path = Path(configured_path).parent / "rules" / "latest.json"
    return path if path.exists() else Path("artifacts/rules/latest.json")


def load_manifest(path: Path) -> dict[str, Any]:
    try:
        value = json.loads(path.read_text(encoding="utf-8"))
    except (FileNotFoundError, json.JSONDecodeError) as exc:
        raise HTTPException(status_code=404, detail="No security rules manifest available") from exc
    if not isinstance(value, dict):
        raise HTTPException(status_code=500, detail="Invalid security rules manifest")
    return value


def validate_sha256(value: str) -> str:
    normalized = value.strip().lower()
    if not SHA256_RE.fullmatch(normalized):
        raise HTTPException(status_code=422, detail="sha256 must be 64 hexadecimal characters")
    return normalized


def validate_package_name(value: str) -> str:
    normalized = value.strip()
    if not PACKAGE_RE.fullmatch(normalized):
        raise HTTPException(status_code=422, detail="Invalid Android package name")
    return normalized


def write_manifest(path: Path, manifest: dict[str, Any]) -> dict[str, Any]:
    path.parent.mkdir(parents=True, exist_ok=True)
    manifest["updated_at"] = datetime.now(UTC).isoformat().replace("+00:00", "Z")
    fd, temporary = tempfile.mkstemp(prefix=".rules-", suffix=".json", dir=path.parent)
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as handle:
            json.dump(manifest, handle, ensure_ascii=False, indent=2)
            handle.write("\n")
            handle.flush()
            os.fsync(handle.fileno())
        os.replace(temporary, path)
    finally:
        if os.path.exists(temporary):
            os.unlink(temporary)
    return manifest


def update_catalog(
    manifest: dict[str, Any],
    *,
    catalog: str,
    item: dict[str, Any],
    identifier: str | None = None,
) -> dict[str, Any]:
    entries = manifest.setdefault(catalog, [])
    if not isinstance(entries, list):
        raise HTTPException(status_code=500, detail=f"Invalid {catalog} catalog")
    if identifier is None:
        entries.append(item)
    else:
        for index, current in enumerate(entries):
            if current.get("sha256") == identifier or current.get("package_name") == identifier:
                entries[index] = item
                break
        else:
            raise HTTPException(status_code=404, detail="Catalog entry not found")
    return manifest


def remove_catalog_entry(
    manifest: dict[str, Any],
    *,
    catalog: str,
    identifier: str,
) -> dict[str, Any]:
    entries = manifest.get(catalog)
    if not isinstance(entries, list):
        raise HTTPException(status_code=500, detail=f"Invalid {catalog} catalog")
    filtered = [
        item
        for item in entries
        if item.get("sha256") != identifier and item.get("package_name") != identifier
    ]
    if len(filtered) == len(entries):
        raise HTTPException(status_code=404, detail="Catalog entry not found")
    manifest[catalog] = filtered
    return manifest
