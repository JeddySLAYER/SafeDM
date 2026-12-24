
from fastapi import APIRouter, Depends
from sqlalchemy.orm import Session

from app.core.database import get_db
from app.core.deps import get_current_admin
from app.models import User
from app.schemas.admin import (
    AdminAggregationRunResponse,
    AdminPatchActionRequest,
    AdminStatsResponse,
    AdminTenantPolicyRequest,
    AdminTenantPolicyResponse,
)
from app.services.admin_service import AdminService
from app.services.audit_service import record_access


# Domain router: kept separate so admin modules stay small and reviewable.

router = APIRouter(prefix="/admin", tags=["admin"])

@router.get("/stats", response_model=AdminStatsResponse)
def admin_stats(
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return AdminService(db).stats()


@router.get("/operations/overview")
def admin_operations_overview(
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return AdminService(db).operations_overview()


@router.post("/operations/patches/approve")
def admin_approve_patch(
    payload: AdminPatchActionRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    result = AdminService(db).approve_patch(
        payload.version, current_admin, payload.rollout_percentage
    )
    record_access(db, user_id=current_admin.id, action="approve_patch", resource=payload.version, purpose="Admin deployment approval")
    db.commit()
    return result


@router.post("/operations/patches/rollback")
def admin_rollback_patch(
    payload: AdminPatchActionRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    result = AdminService(db).rollback_patch(payload.version, current_admin)
    record_access(db, user_id=current_admin.id, action="rollback_patch", resource=payload.version, purpose="Admin deployment rollback")
    db.commit()
    return result


@router.post("/operations/aggregation", response_model=AdminAggregationRunResponse)
def admin_request_aggregation(
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    result = AdminService(db).request_aggregation(current_admin)
    record_access(db, user_id=current_admin.id, action="request_aggregation", resource="weekly_patch", purpose="Manual aggregation request")
    db.commit()
    return result


@router.put("/operations/policies", response_model=AdminTenantPolicyResponse)
def admin_save_policy(
    payload: AdminTenantPolicyRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    result = AdminService(db).save_tenant_policy(payload, current_admin)
    record_access(db, user_id=current_admin.id, action="update_policy", resource=payload.tenant_key, purpose="Tenant threshold configuration")
    db.commit()
    return result
