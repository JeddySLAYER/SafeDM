
from fastapi import APIRouter, Depends, Query
from sqlalchemy.orm import Session

from app.core.database import get_db
from app.core.deps import get_current_admin
from app.models import User
from app.models.enums import ReportStatus, ThreatStatus
from app.schemas.admin import (
    AdminFalsePositiveRequest,
    AdminReportItem,
    AdminReportListResponse,
    AdminThreatDetailResponse,
    AdminThreatListResponse,
    ThreatSeverityUpdateRequest,
    ThreatStatusUpdateRequest,
)
from app.schemas.report import ReportResponse, ThreatResponse
from app.services.admin_service import AdminService
from app.services.audit_service import record_access


# Domain router: kept separate so admin modules stay small and reviewable.

router = APIRouter(prefix="/admin", tags=["admin"])

@router.get("/reports", response_model=AdminReportListResponse)
def admin_list_reports(
    page: int = Query(1, ge=1),
    page_size: int = Query(20, ge=1, le=100),
    status_filter: ReportStatus | None = Query(default=None, alias="status"),
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return AdminService(db).list_reports(
        page=page, page_size=page_size, status=status_filter
    )


@router.delete("/reports/{report_id}", response_model=ReportResponse)
def admin_withdraw_report(
    report_id: int,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return AdminService(db).withdraw_report(report_id)


@router.get("/reports/{report_id}", response_model=AdminReportItem)
def admin_get_report(
    report_id: int,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    record_access(
        db,
        user_id=current_admin.id,
        action="admin_report_content_view",
        resource=str(report_id),
        purpose="Review community report content",
    )
    result = AdminService(db).get_report_detail(report_id)
    db.commit()
    return result


@router.get("/threats", response_model=AdminThreatListResponse)
def admin_list_threats(
    page: int = Query(1, ge=1),
    page_size: int = Query(20, ge=1, le=100),
    status_filter: ThreatStatus | None = Query(default=None, alias="status"),
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return AdminService(db).list_threats(
        page=page, page_size=page_size, status=status_filter
    )


@router.get("/threats/{threat_id}", response_model=AdminThreatDetailResponse)
def admin_get_threat(
    threat_id: int,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return AdminService(db).get_threat_detail(threat_id)


@router.put("/threats/{threat_id}/status", response_model=ThreatResponse)
def admin_update_threat_status(
    threat_id: int,
    payload: ThreatStatusUpdateRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return AdminService(db).update_threat_status(threat_id, payload.status)


@router.put("/threats/{threat_id}/severity", response_model=ThreatResponse)
def admin_update_threat_severity(
    threat_id: int,
    payload: ThreatSeverityUpdateRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return AdminService(db).update_threat_severity(threat_id, payload.severity)


@router.put("/threats/{threat_id}/false-positive", response_model=ThreatResponse)
def admin_flag_false_positive(
    threat_id: int,
    payload: AdminFalsePositiveRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    result = AdminService(db).flag_false_positive(threat_id, payload.value)
    record_access(db, user_id=current_admin.id, action="flag_false_positive", resource=str(threat_id), purpose="Manual threat moderation")
    db.commit()
    return result
