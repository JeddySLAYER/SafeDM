
from fastapi import APIRouter, Depends, status
from sqlalchemy.orm import Session

from app.core.database import get_db
from app.core.deps import get_current_admin
from app.models import User
from app.schemas.guide import (
    GuideArticleCreateRequest,
    GuideArticleResponse,
    GuideArticleUpdateRequest,
    GuideCategoryCreateRequest,
    GuideCategoryResponse,
    GuideCategoryUpdateRequest,
)
from app.services.guide_service import GuideService


# Domain router: kept separate so admin modules stay small and reviewable.

router = APIRouter(prefix="/admin", tags=["admin"])

@router.get("/guide/categories", response_model=list[GuideCategoryResponse])
def admin_list_guide_categories(
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return GuideService(db).list_categories(published_only=False)


@router.get("/guide/articles/{article_id}", response_model=GuideArticleResponse)
def admin_get_article(
    article_id: int,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return GuideService(db).get_article(article_id, published_only=False)


@router.post(
    "/guide/categories",
    response_model=GuideCategoryResponse,
    status_code=status.HTTP_201_CREATED,
)
def admin_create_category(
    payload: GuideCategoryCreateRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return GuideService(db).create_category(payload)


@router.put("/guide/categories/{category_id}", response_model=GuideCategoryResponse)
def admin_update_category(
    category_id: int,
    payload: GuideCategoryUpdateRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return GuideService(db).update_category(category_id, payload)


@router.delete("/guide/categories/{category_id}", status_code=status.HTTP_204_NO_CONTENT)
def admin_delete_category(
    category_id: int,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    GuideService(db).delete_category(category_id)
    return None


@router.post(
    "/guide/articles",
    response_model=GuideArticleResponse,
    status_code=status.HTTP_201_CREATED,
)
def admin_create_article(
    payload: GuideArticleCreateRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return GuideService(db).create_article(payload)


@router.put("/guide/articles/{article_id}", response_model=GuideArticleResponse)
def admin_update_article(
    article_id: int,
    payload: GuideArticleUpdateRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return GuideService(db).update_article(article_id, payload)


@router.delete("/guide/articles/{article_id}", status_code=status.HTTP_204_NO_CONTENT)
def admin_delete_article(
    article_id: int,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    GuideService(db).delete_article(article_id)
    return None
