from fastapi import APIRouter

from app.api.v1 import analysis, applications, auth, bulletins, guide, health, files, intel, legal, links, models, reports, rules, threats, users
from app.api.v1.admin import router as admin_router

api_router = APIRouter()
api_router.include_router(health.router, tags=["health"])
api_router.include_router(auth.router)
api_router.include_router(users.router)
api_router.include_router(applications.router)
api_router.include_router(analysis.router)
api_router.include_router(models.router)
api_router.include_router(rules.router)
api_router.include_router(intel.router)
api_router.include_router(bulletins.router)
api_router.include_router(links.router)
api_router.include_router(files.router)
api_router.include_router(reports.router)
api_router.include_router(threats.router)
api_router.include_router(guide.router)
api_router.include_router(legal.router)
api_router.include_router(admin_router)
