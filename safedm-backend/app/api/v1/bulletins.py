"""Actualités de sécurité : flux public (sans compte) et rédaction réservée aux admins."""

from datetime import datetime

from fastapi import APIRouter, Depends, Query, Response, status
from sqlalchemy.orm import Session

from app.core.database import get_db
from app.core.deps import get_current_admin
from app.models import User
from app.schemas.bulletin import BulletinAdmin, BulletinPublic, BulletinWrite
from app.services.bulletin_service import BulletinService
from app.services.fcm_service import FcmService

router = APIRouter(tags=["bulletins"])


@router.get("/bulletins", response_model=list[BulletinPublic])
def public_bulletins(
    response: Response,
    since: datetime | None = Query(default=None, description="Seulement les bulletins publiés après cette date"),
    db: Session = Depends(get_db),
):
    # Pas d'identifiant ni de jeton : le serveur ne sait pas qui lit quoi.
    response.headers["Cache-Control"] = "public, max-age=300"
    return BulletinService(db).public_feed(since)


@router.get("/admin/bulletins", response_model=list[BulletinAdmin])
def admin_list(current_admin: User = Depends(get_current_admin), db: Session = Depends(get_db)):
    _ = current_admin
    return BulletinService(db).list_all()


@router.post("/admin/bulletins", response_model=BulletinAdmin, status_code=status.HTTP_201_CREATED)
def admin_create(payload: BulletinWrite, current_admin: User = Depends(get_current_admin), db: Session = Depends(get_db)):
    return BulletinService(db).create(payload, current_admin.id)


@router.put("/admin/bulletins/{bulletin_id}", response_model=BulletinAdmin)
def admin_update(bulletin_id: int, payload: BulletinWrite, current_admin: User = Depends(get_current_admin), db: Session = Depends(get_db)):
    _ = current_admin
    return BulletinService(db).update(bulletin_id, payload)


@router.post("/admin/bulletins/{bulletin_id}/publish", response_model=BulletinAdmin)
def admin_publish(
    bulletin_id: int,
    push: bool = Query(default=False, description="Prévenir les téléphones tout de suite (push) au lieu d'attendre leur relevé de 6 h"),
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    bulletin = BulletinService(db).publish(bulletin_id)
    # Une panne de push ne doit jamais empêcher la publication : le statut est rendu à l'admin.
    bulletin.push_status = FcmService().notify_news(bulletin.id, urgent=bulletin.level == "urgent").value if push else None
    return bulletin


@router.post("/admin/bulletins/{bulletin_id}/unpublish", response_model=BulletinAdmin)
def admin_unpublish(bulletin_id: int, current_admin: User = Depends(get_current_admin), db: Session = Depends(get_db)):
    _ = current_admin
    return BulletinService(db).unpublish(bulletin_id)


@router.delete("/admin/bulletins/{bulletin_id}", status_code=status.HTTP_204_NO_CONTENT)
def admin_delete(bulletin_id: int, current_admin: User = Depends(get_current_admin), db: Session = Depends(get_db)):
    _ = current_admin
    BulletinService(db).delete(bulletin_id)
