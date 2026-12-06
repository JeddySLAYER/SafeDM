from datetime import datetime
from enum import Enum

from pydantic import BaseModel, Field, field_validator


class LinkVerdict(str, Enum):
    DANGEROUS = "DANGEROUS"
    SUSPICIOUS = "SUSPICIOUS"
    # Aucun signal trouvé par des sources qui ont répondu. Jamais « sûr » : l'absence de signal n'est pas une preuve.
    NO_SIGNAL = "NO_SIGNAL"
    # Pas assez de sources ont répondu pour conclure.
    UNKNOWN = "UNKNOWN"


class SourceStatus(str, Enum):
    MALICIOUS = "MALICIOUS"
    SUSPICIOUS = "SUSPICIOUS"
    CLEAN = "CLEAN"
    UNAVAILABLE = "UNAVAILABLE"


class LinkCheckRequest(BaseModel):
    url: str = Field(min_length=4, max_length=2048)

    @field_validator("url")
    @classmethod
    def normalize(cls, value: str) -> str:
        value = value.strip()
        if "://" not in value:
            value = "https://" + value
        return value


class LinkSource(BaseModel):
    name: str
    status: SourceStatus
    detail: str | None = None


class LinkReason(BaseModel):
    code: str
    title: str
    detail: str
    weight: int = 0


class LinkCheckResponse(BaseModel):
    url: str
    final_url: str | None = None
    verdict: LinkVerdict
    # 0-100 : à quel point le verdict est étayé (nombre et accord des sources), pas une probabilité.
    confidence: int
    headline: str
    reasons: list[LinkReason]
    sources: list[LinkSource]
    page_inspected: bool
    checked_at: datetime
