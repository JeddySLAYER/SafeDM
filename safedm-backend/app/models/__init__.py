"""SQLAlchemy models for SafeDM."""

from app.models.bulletin import Bulletin
from app.models.community_report import CommunityReport
from app.models.access_audit_log import AccessAuditLog
from app.models.admin_operations import AggregationRun, ModelDeviceReceipt, PatchDeployment, TenantPolicy
from app.models.ml_ops import MlDataset, MlModelArtifact, MlTrainRun
from app.models.report_training_review import ReportTrainingReview
from app.models.device import Device
from app.models.enums import (
    ReportSource,
    ReportStatus,
    ThreatSeverity,
    ThreatStatus,
    VirusTotalResult,
    VirusTotalScanStatus,
)
from app.models.legal import LegalAcceptance, LegalDocument
from app.models.guide_article import GuideArticle
from app.models.guide_category import GuideCategory
from app.models.link_gate_event import LinkGateEvent
from app.models.monitoring_preference import MonitoringPreference
from app.models.supported_application import SupportedApplication
from app.models.threat import Threat
from app.models.threat_url import ThreatUrl
from app.models.user import User
from app.models.virustotal_scan import VirusTotalScan

__all__ = [
    "Bulletin",
    "User",
    "Device",
    "SupportedApplication",
    "MonitoringPreference",
    "Threat",
    "CommunityReport",
    "AccessAuditLog",
    "PatchDeployment",
    "ModelDeviceReceipt",
    "AggregationRun",
    "TenantPolicy",
    "MlDataset",
    "MlModelArtifact",
    "MlTrainRun",
    "ReportTrainingReview",
    "ThreatUrl",
    "VirusTotalScan",
    "LegalDocument",
    "LegalAcceptance",
    "GuideCategory",
    "GuideArticle",
    "LinkGateEvent",
    "ThreatSeverity",
    "ThreatStatus",
    "ReportSource",
    "ReportStatus",
    "VirusTotalScanStatus",
    "VirusTotalResult",
]
