"""Tendances agrégées des signalements : par famille d'arnaque, jamais par message ni par personne."""

from datetime import UTC, datetime, timedelta

from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.models import CommunityReport, Threat
from app.models.enums import ReportStatus

WINDOW = timedelta(days=7)
# En dessous, une famille n'est pas montrée : trop peu de signalements pour rester anonymes et significatifs.
MIN_REPORTS = 5


def community_trends(db: Session, now: datetime | None = None) -> dict:
    now = now or datetime.now(UTC)
    start, previous_start = now - WINDOW, now - 2 * WINDOW

    def counts(since: datetime, until: datetime) -> dict[str, int]:
        rows = db.execute(
            select(Threat.category, func.count(CommunityReport.id))
            .join(CommunityReport, CommunityReport.threat_id == Threat.id)
            .where(
                Threat.category.is_not(None),
                Threat.false_positive.is_(False),
                CommunityReport.status == ReportStatus.ACTIVE,
                CommunityReport.created_at >= since,
                CommunityReport.created_at < until,
            )
            .group_by(Threat.category)
        )
        return {category: count for category, count in rows}

    current, previous = counts(start, now), counts(previous_start, start)
    trends = []
    for category, reports in current.items():
        if reports < MIN_REPORTS:
            continue
        before = previous.get(category, 0)
        # Pas de pourcentage quand la semaine précédente était trop faible : « +400 % » sur 1 signalement trompe.
        change = round((reports - before) * 100 / before) if before >= MIN_REPORTS else None
        trends.append({"category": category, "reports": reports, "change_percent": change})
    trends.sort(key=lambda t: t["reports"], reverse=True)
    return {"window_days": WINDOW.days, "generated_at": now, "trends": trends}
