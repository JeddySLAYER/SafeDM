"""Vérification d'un lien demandée par l'utilisateur (sans compte). Le lien seul est envoyé, jamais le message."""

from fastapi import APIRouter, Depends, Request
from sqlalchemy.orm import Session

from app.core.config import get_settings
from app.core.database import get_db
from app.core.rate_limit import check_rate_limit
from app.schemas.link_check import LinkCheckRequest, LinkCheckResponse
from app.services.link_check.service import LinkCheckService

router = APIRouter(prefix="/links", tags=["links"])


@router.post("/check", response_model=LinkCheckResponse)
def check_link(payload: LinkCheckRequest, request: Request, db: Session = Depends(get_db)):
    if get_settings().rate_limit_enabled:
        check_rate_limit(request, "/links")
    return LinkCheckService(db).check(payload.url)
