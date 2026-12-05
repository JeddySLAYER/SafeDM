import hashlib
import json
from pathlib import Path

from fastapi import APIRouter, Depends, HTTPException
from fastapi.responses import JSONResponse
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.config import get_settings
from app.core.database import get_db
from app.core.deps import get_current_user
from app.models import User
from app.models.admin_operations import ModelDeviceReceipt

router = APIRouter(prefix="/rules", tags=["rules"])


@router.get("/latest")
def latest_rules_manifest(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    _ = current_user
    _ = db
    path = Path(get_settings().model_patch_manifest_path).parent / "rules" / "latest.json"
    if not path.exists():
        path = Path("artifacts/rules/latest.json")
    try:
        loaded = json.loads(path.read_text(encoding="utf-8"))
        if not isinstance(loaded, dict):
            raise TypeError("invalid rules manifest")
        version = loaded.get("version")
        public_key_hex = loaded.get("public_key_hex")
        if not version:
            raise ValueError("invalid rules manifest")
        if not public_key_hex:
            raise HTTPException(
                status_code=404,
                detail="Rules manifest without public_key_hex",
            )
        manifest = {
            "version": version,
            "artifact_sha256": loaded.get("artifact_sha256"),
            "public_key_hex": public_key_hex,
            "rules": loaded.get("rules") or {},
            "blocklists": loaded.get("blocklists") or {},
            # These are metadata-only catalogs: the mobile compares hashes
            # locally and never uploads the file bytes to this endpoint.
            "official_apps": loaded.get("official_apps") or [],
            "known_file_hashes": loaded.get("known_file_hashes") or [],
            "feature_flags": loaded.get("feature_flags") or {},
            "rollout": loaded.get("rollout") or {"stage": "canary", "percentage": 0},
            "updated_at": loaded.get("updated_at"),
        }
        return JSONResponse(content=manifest, headers={"Cache-Control": "no-store"})
    except (FileNotFoundError, json.JSONDecodeError, TypeError) as exc:
        raise HTTPException(status_code=404, detail="No rules manifest available") from exc


@router.post("/ack", status_code=204)
def acknowledge_rules(
    payload: dict,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    version = payload.get("version")
    if not version:
        raise HTTPException(status_code=400, detail="version required")
    path = Path(get_settings().model_patch_manifest_path).parent / "rules" / "latest.json"
    if not path.exists():
        path = Path("artifacts/rules/latest.json")
    try:
        loaded = json.loads(path.read_text(encoding="utf-8"))
    except (FileNotFoundError, json.JSONDecodeError) as exc:
        raise HTTPException(status_code=404, detail="No rules manifest available") from exc
    if not isinstance(loaded, dict) or loaded.get("version") != version:
        raise HTTPException(status_code=409, detail="Rules version is not the active manifest")
    device_identifier = payload.get("device_identifier") or ""
    device_hash = hashlib.sha256(device_identifier.encode("utf-8")).hexdigest()
    receipt = db.scalar(
        select(ModelDeviceReceipt).where(
            ModelDeviceReceipt.version == version,
            ModelDeviceReceipt.user_id == current_user.id,
            ModelDeviceReceipt.device_hash == device_hash,
        )
    )
    if receipt is None:
        receipt = ModelDeviceReceipt(
            version=version,
            user_id=current_user.id,
            device_hash=device_hash,
            app_version=payload.get("app_version") or "",
            status="applied",
        )
    else:
        receipt.app_version = payload.get("app_version") or receipt.app_version
        receipt.status = "applied"
    db.add(receipt)
    db.commit()
    return
