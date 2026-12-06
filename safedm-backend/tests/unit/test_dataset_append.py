import json
from types import SimpleNamespace

import pytest
from fastapi import HTTPException

from app.services import ml_ops_service
from app.services.ml_ops_service import MlOpsService


class FakeDb:
    def __init__(self, row):
        self.row = row

    def get(self, _model, _id):
        return self.row

    def flush(self):
        pass


def _service(cases):
    row = SimpleNamespace(
        id=1, name="d", source="upload", created_at=None, created_by_user_id=1,
        content_json=json.dumps(cases), sample_count=len(cases), benign_count=0, malicious_count=0,
    )
    service = MlOpsService(FakeDb(row))
    service._dataset_public = lambda r, **_: {"id": r.id, "sample_count": r.sample_count}  # type: ignore[method-assign]
    return service, row


def test_append_ignores_duplicates_and_updates_counts():
    service, row = _service([{"message": "Bonjour  Koffi", "expected": "legitimate"}])
    result = service.append_cases(1, [
        {"message": "bonjour koffi", "expected": "legitimate"},
        {"message": "Gagnez 500000 F", "expected": "malicious"},
    ])
    assert (result["added"], result["duplicates"], result["sample_count"]) == (1, 1, 2)
    assert row.malicious_count == 1 and row.benign_count == 1


def test_append_respects_max(monkeypatch):
    monkeypatch.setattr(ml_ops_service, "MAX_SAMPLES", 2)
    service, _ = _service([{"message": "a", "expected": "legitimate"}, {"message": "b", "expected": "legitimate"}])
    with pytest.raises(HTTPException):
        service.append_cases(1, [{"message": "c", "expected": "malicious"}])


def test_append_unknown_dataset():
    service = MlOpsService(FakeDb(None))
    with pytest.raises(HTTPException) as err:
        service.append_cases(9, [{"message": "x", "expected": "malicious"}])
    assert err.value.status_code == 404
