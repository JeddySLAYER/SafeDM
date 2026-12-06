"""Recherche de l'empreinte d'un fichier. Le fichier et son nom ne sont jamais envoyés."""

from fastapi import APIRouter, Request

from app.core.config import get_settings
from app.core.rate_limit import check_rate_limit
from app.schemas.file_check import FileCheckRequest, FileCheckResponse
from app.services.file_check.service import FileCheckService

router = APIRouter(prefix="/files", tags=["files"])


@router.post("/check", response_model=FileCheckResponse)
def check_file(payload: FileCheckRequest, request: Request):
    if get_settings().rate_limit_enabled:
        check_rate_limit(request, "/files")
    return FileCheckService().check(payload.sha256)
