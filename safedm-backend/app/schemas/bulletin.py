from datetime import datetime
from typing import Literal

from pydantic import BaseModel, ConfigDict, Field, HttpUrl

Level = Literal["info", "warning", "urgent"]
Category = Literal["MOBILE_MONEY", "FAKE_CONTEST", "JOB_OFFER", "INVESTMENT", "IMPERSONATION", "PHISHING_LINK", "SOFTWARE_UPDATE", "GENERAL"]


class BulletinWrite(BaseModel):
    # Lu sur un téléphone, par des personnes pressées : court et concret.
    title: str = Field(min_length=5, max_length=120)
    body: str = Field(min_length=20, max_length=1500)
    level: Level = "info"
    category: Category | None = None
    action: str | None = Field(default=None, max_length=160)
    source_name: str | None = Field(default=None, max_length=80)
    source_url: HttpUrl | None = None
    expires_at: datetime | None = None


class BulletinAdmin(BulletinWrite):
    model_config = ConfigDict(from_attributes=True)

    id: int
    status: str
    external_id: str | None = None
    published_at: datetime | None = None
    created_at: datetime
    source_url: str | None = None
    # Résultat de l'envoi push demandé à la publication : sent, not_configured ou failed.
    push_status: str | None = None


class BulletinPublic(BaseModel):
    """Ce que l'app reçoit : rien sur l'auteur ni sur l'état interne."""

    model_config = ConfigDict(from_attributes=True)

    id: int
    title: str
    body: str
    level: str
    category: str | None = None
    action: str | None = None
    source_name: str | None = None
    source_url: str | None = None
    published_at: datetime
    expires_at: datetime | None = None
