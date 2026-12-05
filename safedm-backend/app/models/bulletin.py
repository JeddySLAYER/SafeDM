from datetime import datetime

from sqlalchemy import DateTime, Integer, String, Text
from sqlalchemy.orm import Mapped, mapped_column

from app.core.database import Base
from app.models.mixins import TimestampMixin


class Bulletin(Base, TimestampMixin):
    """Actualité de sécurité destinée aux utilisateurs de l'app.

    Toujours relue par un humain : un brouillon (rédigé à la main ou proposé à partir d'une
    source comme CISA KEV) n'est visible dans l'app qu'une fois publié.
    """

    __tablename__ = "bulletins"

    id: Mapped[int] = mapped_column(primary_key=True, autoincrement=True)
    title: Mapped[str] = mapped_column(String(120), nullable=False)
    body: Mapped[str] = mapped_column(Text, nullable=False)
    # info : à savoir ; warning : arnaque en cours ; urgent : agir maintenant (mise à jour, faille exploitée).
    level: Mapped[str] = mapped_column(String(16), nullable=False, default="info")
    category: Mapped[str | None] = mapped_column(String(32), nullable=True)
    action: Mapped[str | None] = mapped_column(String(160), nullable=True)
    source_name: Mapped[str | None] = mapped_column(String(80), nullable=True)
    source_url: Mapped[str | None] = mapped_column(String(512), nullable=True)
    # Identifiant externe (ex. CVE) : évite de proposer deux fois le même brouillon.
    external_id: Mapped[str | None] = mapped_column(String(64), nullable=True, unique=True)
    status: Mapped[str] = mapped_column(String(16), nullable=False, default="draft", index=True)
    published_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True, index=True)
    expires_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    created_by_user_id: Mapped[int | None] = mapped_column(Integer, nullable=True)
