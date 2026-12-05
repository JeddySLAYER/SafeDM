from datetime import UTC, date, datetime, timedelta

import pytest
from fastapi import HTTPException
from sqlalchemy import create_engine
from sqlalchemy.orm import Session

from app.models import Bulletin
from app.schemas.bulletin import BulletinWrite
from app.services.bulletin_drafts import kev_drafts
from app.services.bulletin_service import BulletinService


@pytest.fixture()
def db():
    engine = create_engine("sqlite://")
    Bulletin.__table__.create(engine)
    with Session(engine) as session:
        yield session


def _draft(title="Arnaque au faux agent Flooz en cours", **kw):
    return BulletinWrite(title=title, body="Des escrocs appellent en se faisant passer pour Flooz et demandent votre code.", **kw)


def test_only_published_and_unexpired_bulletins_reach_the_app(db):
    service = BulletinService(db)
    draft = service.create(_draft(), author_id=1)
    assert service.public_feed() == []
    service.publish(draft.id)
    assert [b.id for b in service.public_feed()] == [draft.id]
    expired = service.publish(service.create(_draft("Vieille alerte terminée", expires_at=datetime.now(UTC) - timedelta(days=1)), 1).id)
    assert expired.id not in [b.id for b in service.public_feed()]
    service.unpublish(draft.id)
    assert service.public_feed() == []


def test_since_returns_only_newer(db):
    service = BulletinService(db)
    first = service.publish(service.create(_draft(), 1).id)
    later = datetime.now(UTC) + timedelta(seconds=1)
    assert [b.id for b in service.public_feed(since=first.published_at - timedelta(seconds=1))] == [first.id]
    assert service.public_feed(since=later) == []


def test_published_bulletin_cannot_be_deleted(db):
    service = BulletinService(db)
    published = service.publish(service.create(_draft(), 1).id)
    with pytest.raises(HTTPException):
        service.delete(published.id)


def test_kev_drafts_keep_only_phone_related_recent_flaws():
    catalog = {
        "vulnerabilities": [
            {"cveID": "CVE-2026-0001", "vendorProject": "Google", "product": "Android Framework", "dateAdded": "2026-12-01"},
            {"cveID": "CVE-2026-0002", "vendorProject": "Meta Platforms", "product": "WhatsApp", "dateAdded": "2026-12-02"},
            {"cveID": "CVE-2026-0003", "vendorProject": "Microsoft", "product": "Exchange Server", "dateAdded": "2026-12-02"},
            {"cveID": "CVE-2025-0004", "vendorProject": "Google", "product": "Chromium V8", "dateAdded": "2025-01-01"},
        ]
    }
    drafts = kev_drafts(catalog, since=date(2026, 11, 20))
    assert [cve for cve, _ in drafts] == ["CVE-2026-0001", "CVE-2026-0002"]
    _, whatsapp = drafts[1]
    assert whatsapp.level == "urgent" and "WhatsApp" in whatsapp.title and "Play Store" in whatsapp.action


def test_trends_hide_small_categories_and_compare_weeks():
    from app.models import CommunityReport, Threat, User
    from app.models.enums import ReportSource, ReportStatus
    from app.services.trends_service import community_trends

    engine = create_engine("sqlite://")
    for model in (User, Threat, CommunityReport):
        model.__table__.create(engine, checkfirst=True)
    now = datetime(2026, 12, 5, tzinfo=UTC)
    with Session(engine) as db:
        users = [User(username=f"u{i}", password_hash="x") for i in range(20)]
        db.add_all(users)
        db.flush()
        money = Threat(raw_hash="a" * 64, normalized_hash="a" * 64, category="MOBILE_MONEY")
        contest = Threat(raw_hash="b" * 64, normalized_hash="b" * 64, category="CONTEST")
        db.add_all([money, contest])
        db.flush()
        for i in range(8):  # cette semaine
            db.add(CommunityReport(threat_id=money.id, user_id=users[i].id, source=ReportSource.DIRECT_REPORT, status=ReportStatus.ACTIVE, created_at=now - timedelta(days=1)))
        for i in range(8, 13):  # semaine précédente
            db.add(CommunityReport(threat_id=money.id, user_id=users[i].id, source=ReportSource.DIRECT_REPORT, status=ReportStatus.ACTIVE, created_at=now - timedelta(days=10)))
        for i in range(13, 16):  # trop peu : caché
            db.add(CommunityReport(threat_id=contest.id, user_id=users[i].id, source=ReportSource.DIRECT_REPORT, status=ReportStatus.ACTIVE, created_at=now - timedelta(days=1)))
        db.commit()
        result = community_trends(db, now)
    assert result["trends"] == [{"category": "MOBILE_MONEY", "reports": 8, "change_percent": 60}]
