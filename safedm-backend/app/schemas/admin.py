from typing import Optional

from pydantic import BaseModel, Field

from app.models.enums import (
    ReportSource,
    ReportStatus,
    ThreatSeverity,
    ThreatStatus,
    VirusTotalResult,
    VirusTotalScanStatus,
)
from app.schemas.monitoring import MonitoringPreferenceResponse
from app.schemas.report import ThreatResponse, ThreatUrlResponse


class SeverityBucket(BaseModel):
    severity: ThreatSeverity
    count: int


class DayCount(BaseModel):
    day: str
    reports: int
    threats: int = 0


class TopThreatItem(BaseModel):
    id: int
    preview: str
    report_count: int
    severity: ThreatSeverity
    status: ThreatStatus


class ProviderHealth(BaseModel):
    jev_configured: bool
    jev_ok: bool
    virustotal_configured: bool
    virustotal_ok: bool
    analysis_demo_mode: bool
    detail: str = ""


class AdminStatsResponse(BaseModel):
    users_count: int
    reports_active_count: int
    reports_withdrawn_count: int
    reports_with_content_count: int = 0
    reports_fingerprint_only_count: int = 0
    threats_active_count: int
    threats_dismissed_count: int
    threats_under_review_count: int = 0
    guide_articles_published: int
    supported_applications: int
    jev_configured: bool
    virustotal_configured: bool
    analysis_demo_mode: bool
    severity_distribution: list[SeverityBucket] = Field(default_factory=list)
    reports_last_7_days: list[DayCount] = Field(default_factory=list)
    top_reported_threats: list[TopThreatItem] = Field(default_factory=list)
    provider_health: Optional[ProviderHealth] = None
    link_gate_events_count: int = 0
    model_metrics: dict = Field(default_factory=dict)


class ThreatStatusUpdateRequest(BaseModel):
    status: ThreatStatus


class ThreatSeverityUpdateRequest(BaseModel):
    severity: ThreatSeverity


class AdminThreatItem(ThreatResponse):
    content_available: bool = False


class AdminThreatListResponse(BaseModel):
    items: list[AdminThreatItem]
    total: int
    page: int
    page_size: int
    status_filter: Optional[ThreatStatus] = None


class AdminUserItem(BaseModel):
    id: int
    username: str
    is_admin: bool
    created_at: str
    devices_count: int = 0
    reports_count: int = 0


class AdminUserListResponse(BaseModel):
    items: list[AdminUserItem]
    total: int
    page: int
    page_size: int


class AdminDeviceItem(BaseModel):
    id: int
    device_identifier: str
    created_at: str
    last_seen_at: Optional[str] = None


class AdminUserDetailResponse(BaseModel):
    id: int
    username: str
    is_admin: bool
    created_at: str
    devices: list[AdminDeviceItem] = Field(default_factory=list)
    monitoring: list[MonitoringPreferenceResponse] = Field(default_factory=list)
    reports_count: int = 0


class AdminUserUpdateRequest(BaseModel):
    is_admin: Optional[bool] = None


class AdminReportItem(BaseModel):
    id: int
    threat_id: int
    user_id: int
    username: str
    source: ReportSource
    status: ReportStatus
    created_at: str
    withdrawn_at: Optional[str] = None
    severity: ThreatSeverity
    threat_preview: str
    report_count: int
    content_available: bool = False
    content: Optional[str] = None
    similarity_hash: Optional[str] = None
    community_score: float = 0
    false_positive: bool = False


class AdminReportListResponse(BaseModel):
    items: list[AdminReportItem]
    total: int
    page: int
    page_size: int
    status_filter: Optional[ReportStatus] = None


class AdminReportTrainingItem(BaseModel):
    report_id: int = Field(gt=0)
    expected: str = Field(min_length=1, max_length=64)


class AdminReportsDatasetRequest(BaseModel):
    name: str = Field(min_length=1, max_length=255)
    items: list[AdminReportTrainingItem] = Field(min_length=1, max_length=1000)


class AdminReportLabelRequest(BaseModel):
    expected: str = Field(min_length=1, max_length=16)


class ApplicationCreateRequest(BaseModel):
    name: str = Field(min_length=1, max_length=64)
    package_name: str = Field(min_length=2, max_length=255)
    is_enabled: bool = True


class ApplicationUpdateRequest(BaseModel):
    name: Optional[str] = Field(default=None, min_length=1, max_length=64)
    is_enabled: Optional[bool] = None


class VirusTotalScanItem(BaseModel):
    id: int
    status: VirusTotalScanStatus
    result: VirusTotalResult
    scanned_at: str


class AdminThreatUrlDetail(ThreatUrlResponse):
    scans: list[VirusTotalScanItem] = Field(default_factory=list)


class AdminThreatDetailResponse(ThreatResponse):
    urls: list[AdminThreatUrlDetail] = Field(default_factory=list)
    content_available: bool = False


class LinkGateEventItem(BaseModel):
    id: int
    user_id: Optional[int] = None
    username: Optional[str] = None
    url: str
    domain: Optional[str] = None
    decision: str
    risk_score: int
    severity: str
    status: str
    created_at: str


class LinkGateEventListResponse(BaseModel):
    items: list[LinkGateEventItem]
    total: int
    page: int
    page_size: int


class AdminAuditItem(BaseModel):
    id: int
    username: str
    action: str
    resource: str
    purpose: str
    created_at: str


class AdminOperationsOverview(BaseModel):
    patch: dict
    aggregation: dict
    policy: dict
    retention: dict
    audit: list[AdminAuditItem] = Field(default_factory=list)


class AdminPatchActionRequest(BaseModel):
    version: str = Field(min_length=1, max_length=128)
    rollout_percentage: int = Field(default=5, ge=1, le=100)


class AdminTenantPolicyRequest(BaseModel):
    tenant_key: str = Field(min_length=1, max_length=128)
    region: str = Field(default="global", min_length=1, max_length=64)
    safe_score: int = Field(ge=0, le=100)
    suspicious_score: int = Field(ge=0, le=100)
    critical_score: int = Field(ge=0, le=100)
    escalation_confidence: float = Field(ge=0, le=1)


class AdminFalsePositiveRequest(BaseModel):
    value: bool = True


class SecurityOfficialAppRequest(BaseModel):
    package_name: str = Field(min_length=3, max_length=255)
    name: str = Field(min_length=1, max_length=128)
    certificate_sha256: str = Field(min_length=64, max_length=64)


class SecurityFileHashRequest(BaseModel):
    sha256: str = Field(min_length=64, max_length=64)
    label: str = Field(min_length=1, max_length=128)
    file_type: Optional[str] = Field(default=None, max_length=32)


class SecurityRulesPublishRequest(BaseModel):
    version: str = Field(min_length=1, max_length=128)
    rollout_percentage: int = Field(default=0, ge=0, le=100)
    rollout_stage: str = Field(default="canary", min_length=1, max_length=32)


class AdminAggregationRunResponse(BaseModel):
    id: int
    status: str
    message: str
    created_at: str


class AdminTenantPolicyResponse(AdminTenantPolicyRequest):
    id: int
    updated_at: str
