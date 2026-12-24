"""Admin endpoints for the privacy-preserving Security Center catalog.

These routes publish metadata only: package names, certificate fingerprints,
file hashes, and rollout controls. The mobile app never uploads the file
itself to these endpoints.
"""

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session

from app.core.config import get_settings
from app.core.database import get_db
from app.core.deps import get_current_admin
from app.models import User
from app.schemas.admin import (
    SecurityFileHashRequest,
    SecurityOfficialAppRequest,
    SecurityRulesPublishRequest,
)
from app.services.audit_service import record_access
from app.services.security_rules_service import (
    load_manifest,
    manifest_path,
    remove_catalog_entry,
    update_catalog,
    validate_package_name,
    validate_sha256,
    write_manifest,
)

router = APIRouter(prefix="/admin/security", tags=["admin-security"])


@router.get("/rules")
def admin_security_rules(current_admin: User = Depends(get_current_admin)):
    """Return the active catalog for the administrator dashboard."""
    _ = current_admin
    manifest = load_manifest(manifest_path(get_settings().model_patch_manifest_path))
    return {
        "version": manifest.get("version"),
        "updated_at": manifest.get("updated_at"),
        "rollout": manifest.get("rollout") or {},
        "rules": manifest.get("rules") or {},
        "blocklists": manifest.get("blocklists") or {},
        "official_apps": manifest.get("official_apps") or [],
        "known_file_hashes": manifest.get("known_file_hashes") or [],
        "feature_flags": manifest.get("feature_flags") or {},
    }


@router.post("/rules/apps", status_code=status.HTTP_201_CREATED)
def admin_add_official_app(
    payload: SecurityOfficialAppRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    path = manifest_path(get_settings().model_patch_manifest_path)
    manifest = load_manifest(path)
    package_name = validate_package_name(payload.package_name)
    apps = manifest.setdefault("official_apps", [])
    if any(item.get("package_name") == package_name for item in apps):
        raise HTTPException(status_code=409, detail="Official application already exists")
    item = {
        "package_name": package_name,
        "name": payload.name.strip(),
        "certificate_sha256": validate_sha256(payload.certificate_sha256),
    }
    write_manifest(path, update_catalog(manifest, catalog="official_apps", item=item))
    record_access(
        db,
        user_id=current_admin.id,
        action="security_rules_add_app",
        resource=package_name,
        purpose="Publish official application signature",
    )
    db.commit()
    return item


@router.delete("/rules/apps/{package_name}", status_code=status.HTTP_204_NO_CONTENT)
def admin_remove_official_app(
    package_name: str,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    path = manifest_path(get_settings().model_patch_manifest_path)
    manifest = load_manifest(path)
    normalized = validate_package_name(package_name)
    write_manifest(
        path,
        remove_catalog_entry(manifest, catalog="official_apps", identifier=normalized),
    )
    record_access(
        db,
        user_id=current_admin.id,
        action="security_rules_remove_app",
        resource=normalized,
        purpose="Remove official application signature",
    )
    db.commit()


@router.post("/rules/hashes", status_code=status.HTTP_201_CREATED)
def admin_add_known_hash(
    payload: SecurityFileHashRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    path = manifest_path(get_settings().model_patch_manifest_path)
    manifest = load_manifest(path)
    sha256 = validate_sha256(payload.sha256)
    hashes = manifest.setdefault("known_file_hashes", [])
    if any(item.get("sha256") == sha256 for item in hashes):
        raise HTTPException(status_code=409, detail="File hash already exists")
    item = {"sha256": sha256, "label": payload.label.strip()}
    if payload.file_type:
        item["file_type"] = payload.file_type.strip().lower()
    write_manifest(path, update_catalog(manifest, catalog="known_file_hashes", item=item))
    record_access(
        db,
        user_id=current_admin.id,
        action="security_rules_add_hash",
        resource=sha256,
        purpose="Publish known file fingerprint",
    )
    db.commit()
    return item


@router.delete("/rules/hashes/{sha256}", status_code=status.HTTP_204_NO_CONTENT)
def admin_remove_known_hash(
    sha256: str,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    path = manifest_path(get_settings().model_patch_manifest_path)
    manifest = load_manifest(path)
    normalized = validate_sha256(sha256)
    write_manifest(
        path,
        remove_catalog_entry(manifest, catalog="known_file_hashes", identifier=normalized),
    )
    record_access(
        db,
        user_id=current_admin.id,
        action="security_rules_remove_hash",
        resource=normalized,
        purpose="Remove known file fingerprint",
    )
    db.commit()


@router.post("/rules/publish")
def admin_publish_security_rules(
    payload: SecurityRulesPublishRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    """Advance the catalog rollout without manufacturing a cryptographic signature."""
    path = manifest_path(get_settings().model_patch_manifest_path)
    manifest = load_manifest(path)
    manifest["version"] = payload.version.strip()
    manifest["rollout"] = {
        "stage": payload.rollout_stage.strip().lower(),
        "percentage": payload.rollout_percentage,
    }
    published = write_manifest(path, manifest)
    record_access(
        db,
        user_id=current_admin.id,
        action="security_rules_publish",
        resource=payload.version,
        purpose="Publish security rules manifest",
    )
    db.commit()
    return {
        "version": published["version"],
        "updated_at": published["updated_at"],
        "rollout": published["rollout"],
    }
