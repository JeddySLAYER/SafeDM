"""Admin API package.

The legacy route module remains behavior-compatible while domain-specific
routers are extracted incrementally. Keeping this composition point small
makes the eventual V2 migration a routing change instead of a client rewrite.
"""

from fastapi import APIRouter

from app.api.v1.admin import (
    directory,
    guide,
    ml_data,
    ml_diagnostics,
    ml_training,
    moderation,
    operations,
    security,
)

router = APIRouter()
router.include_router(operations.router)
router.include_router(directory.router)
router.include_router(moderation.router)
router.include_router(guide.router)
router.include_router(ml_data.router)
router.include_router(ml_training.router)
router.include_router(ml_diagnostics.router)
router.include_router(security.router)
