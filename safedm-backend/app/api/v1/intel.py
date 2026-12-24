"""Mises à jour de détection : publiques (sans compte) et sans aucune donnée de l'utilisateur."""

from pathlib import Path

from fastapi import APIRouter, HTTPException
from fastapi.responses import FileResponse, JSONResponse

from app.core.config import get_settings
from app.services import intel_bundle

router = APIRouter(prefix="/intel", tags=["intel"])


def _directory() -> Path:
    return Path(get_settings().intel_dir)


@router.get("/latest")
def latest_intel_manifest():
    manifest = intel_bundle.read_manifest(_directory())
    if manifest is None:
        raise HTTPException(status_code=404, detail="No intel bundle published")
    # Court : un nouveau paquet doit arriver vite, mais le manifeste est minuscule.
    return JSONResponse(content=manifest, headers={"Cache-Control": "public, max-age=300"})


@router.get("/bundles/{version}")
def intel_bundle_file(version: int):
    path = intel_bundle.bundle_path(_directory(), version)
    if path is None:
        raise HTTPException(status_code=404, detail="Unknown intel bundle")
    # Un paquet publié ne change jamais : il peut être mis en cache indéfiniment.
    return FileResponse(path, media_type="application/json", headers={"Cache-Control": "public, max-age=31536000, immutable"})
