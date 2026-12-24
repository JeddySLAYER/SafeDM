from datetime import UTC, datetime

from fastapi import HTTPException, status
from sqlalchemy import or_, select
from sqlalchemy.orm import Session

from app.models import Bulletin
from app.schemas.bulletin import BulletinWrite

PUBLIC_LIMIT = 50


class BulletinService:
    def __init__(self, db: Session):
        self.db = db

    def public_feed(self, since: datetime | None = None, now: datetime | None = None) -> list[Bulletin]:
        now = now or datetime.now(UTC)
        query = (
            select(Bulletin)
            .where(Bulletin.status == "published", Bulletin.published_at.is_not(None), Bulletin.published_at <= now)
            .where(or_(Bulletin.expires_at.is_(None), Bulletin.expires_at > now))
            .order_by(Bulletin.published_at.desc())
            .limit(PUBLIC_LIMIT)
        )
        if since is not None:
            query = query.where(Bulletin.published_at > since)
        return list(self.db.scalars(query))

    def list_all(self) -> list[Bulletin]:
        return list(self.db.scalars(select(Bulletin).order_by(Bulletin.created_at.desc(), Bulletin.id.desc())))

    def get(self, bulletin_id: int) -> Bulletin:
        bulletin = self.db.get(Bulletin, bulletin_id)
        if bulletin is None:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Bulletin introuvable")
        return bulletin

    def create(self, payload: BulletinWrite, author_id: int | None, external_id: str | None = None) -> Bulletin:
        data = payload.model_dump()
        data["source_url"] = str(data["source_url"]) if data.get("source_url") else None
        bulletin = Bulletin(**data, status="draft", created_by_user_id=author_id, external_id=external_id)
        self.db.add(bulletin)
        self.db.commit()
        self.db.refresh(bulletin)
        return bulletin

    def update(self, bulletin_id: int, payload: BulletinWrite) -> Bulletin:
        bulletin = self.get(bulletin_id)
        for key, value in payload.model_dump().items():
            setattr(bulletin, key, str(value) if key == "source_url" and value else value)
        self.db.commit()
        self.db.refresh(bulletin)
        return bulletin

    def publish(self, bulletin_id: int) -> Bulletin:
        bulletin = self.get(bulletin_id)
        if bulletin.status != "published":
            bulletin.status = "published"
            bulletin.published_at = datetime.now(UTC)
        self.db.commit()
        self.db.refresh(bulletin)
        return bulletin

    def unpublish(self, bulletin_id: int) -> Bulletin:
        """Retire de l'app (erreur, arnaque terminée). L'app le retire à sa prochaine synchronisation."""
        bulletin = self.get(bulletin_id)
        bulletin.status = "archived"
        self.db.commit()
        self.db.refresh(bulletin)
        return bulletin

    def delete(self, bulletin_id: int) -> None:
        bulletin = self.get(bulletin_id)
        if bulletin.status == "published":
            raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="Retirez d'abord le bulletin publié")
        self.db.delete(bulletin)
        self.db.commit()

    def exists_external(self, external_id: str) -> bool:
        return self.db.scalar(select(Bulletin.id).where(Bulletin.external_id == external_id)) is not None
