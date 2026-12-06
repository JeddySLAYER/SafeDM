from datetime import datetime

from pydantic import BaseModel, Field, field_validator

from app.schemas.link_check import LinkReason, LinkSource, LinkVerdict


class FileCheckRequest(BaseModel):
    """Seule l'empreinte du fichier arrive ici, jamais le fichier ni son nom."""

    sha256: str = Field(min_length=64, max_length=64)
    size: int | None = Field(default=None, ge=0)

    @field_validator("sha256")
    @classmethod
    def lowercase_hex(cls, value: str) -> str:
        value = value.strip().lower()
        if any(c not in "0123456789abcdef" for c in value):
            raise ValueError("sha256 invalide")
        return value


class FileCheckResponse(BaseModel):
    sha256: str
    verdict: LinkVerdict
    confidence: int
    headline: str
    reasons: list[LinkReason]
    sources: list[LinkSource]
    checked_at: datetime
