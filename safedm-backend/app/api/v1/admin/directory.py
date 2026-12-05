
from fastapi import APIRouter, Depends, Query, status
from sqlalchemy.orm import Session

from app.core.database import get_db
from app.core.deps import get_current_admin
from app.models import User
from app.schemas.admin import (
    AdminUserDetailResponse,
    AdminUserListResponse,
    AdminUserUpdateRequest,
    ApplicationCreateRequest,
    ApplicationUpdateRequest,
    LinkGateEventListResponse,
)
from app.schemas.monitoring import ApplicationResponse
from app.services.admin_service import AdminService


# Domain router: kept separate so admin modules stay small and reviewable.

router = APIRouter(prefix="/admin", tags=["admin"])

@router.get("/users", response_model=AdminUserListResponse)
def admin_list_users(
    page: int = Query(1, ge=1),
    page_size: int = Query(20, ge=1, le=100),
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return AdminService(db).list_users(page=page, page_size=page_size)


@router.get("/users/{user_id}", response_model=AdminUserDetailResponse)
def admin_get_user(
    user_id: int,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return AdminService(db).get_user_detail(user_id)


@router.put("/users/{user_id}", response_model=AdminUserDetailResponse)
def admin_update_user(
    user_id: int,
    payload: AdminUserUpdateRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    return AdminService(db).update_user(
        user_id, is_admin=payload.is_admin, actor=current_admin
    )


@router.get("/applications", response_model=list[ApplicationResponse])
def admin_list_applications(
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return AdminService(db).list_applications()


@router.post(
    "/applications",
    response_model=ApplicationResponse,
    status_code=status.HTTP_201_CREATED,
)
def admin_create_application(
    payload: ApplicationCreateRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return AdminService(db).create_application(payload)


@router.put("/applications/{application_id}", response_model=ApplicationResponse)
def admin_update_application(
    application_id: int,
    payload: ApplicationUpdateRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return AdminService(db).update_application(application_id, payload)


@router.delete(
    "/applications/{application_id}",
    status_code=status.HTTP_204_NO_CONTENT,
)
def admin_delete_application(
    application_id: int,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    AdminService(db).delete_application(application_id)
    return None


@router.get("/link-gate", response_model=LinkGateEventListResponse)
def admin_list_link_gate(
    page: int = Query(1, ge=1),
    page_size: int = Query(20, ge=1, le=100),
    decision: str | None = Query(default=None),
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return AdminService(db).list_link_gate_events(
        page=page, page_size=page_size, decision=decision
    )
