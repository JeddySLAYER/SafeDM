import json

from fastapi import APIRouter, Depends, HTTPException, status
from fastapi.responses import StreamingResponse
from sqlalchemy.orm import Session

from app.core.database import get_db
from app.core.deps import get_current_admin
from app.models import User
from app.models.ml_ops import MlDataset
from app.schemas.admin import (
    AdminReportLabelRequest,
    AdminReportsDatasetRequest,
)
from app.schemas.ml_ops import (
    MlDatasetAppendRequest,
    MlDatasetCreateRequest,
    MlReviewQueueDatasetRequest,
)
from app.services.audit_service import record_access
from app.services.ml_ops_service import MlOpsService


# Domain router: kept separate so admin modules stay small and reviewable.

router = APIRouter(prefix="/admin", tags=["admin"])

@router.get("/ml/datasets")
def admin_list_datasets(
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return {"items": MlOpsService(db).list_datasets()}


@router.get("/ml/datasets/{dataset_id}")
def admin_get_dataset(
    dataset_id: int,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return MlOpsService(db).get_dataset(dataset_id)


@router.get("/ml/datasets/{dataset_id}/cases")
def admin_get_dataset_cases(
    dataset_id: int,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    dataset = db.get(MlDataset, dataset_id)
    if dataset is None:
        raise HTTPException(status_code=404, detail="Dataset introuvable")
    record_access(
        db,
        user_id=current_admin.id,
        action="ml_dataset_cases_view",
        resource=str(dataset_id),
        purpose="Mobile local model diagnostic input",
    )
    db.commit()
    return {"dataset_id": dataset.id, "items": json.loads(dataset.content_json)}


@router.delete("/ml/datasets/{dataset_id}")
def admin_delete_ml_dataset(
    dataset_id: int,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    service = MlOpsService(db)
    files = service.delete_dataset(dataset_id)
    record_access(
        db,
        user_id=current_admin.id,
        action="ml_dataset_delete",
        resource=str(dataset_id),
        purpose="Delete dataset, its runs and local training artifacts",
    )
    db.commit()
    service.remove_training_files(files)
    return {"ok": True, "deleted_dataset_id": dataset_id, "deleted_artifact_count": len(files)}


@router.post("/ml/datasets", status_code=status.HTTP_201_CREATED)
def admin_create_dataset(
    payload: MlDatasetCreateRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    result = MlOpsService(db).create_dataset(
        name=payload.name,
        content=payload.content,
        source=payload.source,
        admin=current_admin,
    )
    record_access(
        db,
        user_id=current_admin.id,
        action="ml_dataset_upload",
        resource=str(result["id"]),
        purpose="Admin ML dataset ingest",
    )
    db.commit()
    return result


@router.post("/ml/datasets/{dataset_id}/append")
def admin_append_dataset(
    dataset_id: int,
    payload: MlDatasetAppendRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    result = MlOpsService(db).append_cases(dataset_id, payload.items)
    record_access(
        db,
        user_id=current_admin.id,
        action="ml_dataset_append",
        resource=str(dataset_id),
        purpose="Admin ML dataset chunked ingest",
    )
    db.commit()
    return result


@router.get("/ml/datasets/{dataset_id}/export.jsonl")
def admin_export_dataset_jsonl(
    dataset_id: int,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    """Une ligne JSON par exemple : lisible en flux par les scripts d'entraînement (train_text_model.py)."""
    dataset = db.get(MlDataset, dataset_id)
    if dataset is None:
        raise HTTPException(status_code=404, detail="Dataset introuvable")
    record_access(
        db,
        user_id=current_admin.id,
        action="ml_dataset_export",
        resource=str(dataset_id),
        purpose="Export dataset for offline training",
    )
    db.commit()
    lines = (json.dumps(c, ensure_ascii=False) for c in json.loads(dataset.content_json))
    return StreamingResponse(
        (line + "\n" for line in lines),
        media_type="application/x-ndjson",
        headers={"Content-Disposition": f'attachment; filename="dataset-{dataset_id}.jsonl"'},
    )


@router.post("/ml/datasets/from-reports", status_code=status.HTTP_201_CREATED)
def admin_create_dataset_from_reports(
    payload: AdminReportsDatasetRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    result = MlOpsService(db).create_dataset_from_reports(
        name=payload.name,
        items=[item.model_dump() for item in payload.items],
        admin=current_admin,
    )
    record_access(
        db,
        user_id=current_admin.id,
        action="ml_dataset_from_reports",
        resource=str(result["id"]),
        purpose="Create human-reviewed training dataset from reports",
    )
    db.commit()
    return result


@router.get("/ml/report-review-queue")
def admin_list_report_review_queue(
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    items = MlOpsService(db).list_report_training_queue()
    record_access(
        db,
        user_id=current_admin.id,
        action="ml_report_queue_view",
        resource="review-queue",
        purpose="Review queued report labels and previews",
    )
    db.commit()
    return {"items": items}


@router.put("/ml/report-review-queue/{report_id}")
def admin_queue_report_for_training(
    report_id: int,
    payload: AdminReportLabelRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    result = MlOpsService(db).queue_report_for_training(
        report_id=report_id,
        expected=payload.expected,
        admin=current_admin,
    )
    record_access(
        db,
        user_id=current_admin.id,
        action="ml_report_label",
        resource=str(report_id),
        purpose=f"Label report as {result['expected']} for training review",
    )
    db.commit()
    return result


@router.delete("/ml/report-review-queue/{report_id}", status_code=status.HTTP_204_NO_CONTENT)
def admin_remove_report_from_training_queue(
    report_id: int,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    MlOpsService(db).remove_report_from_training_queue(report_id)
    record_access(
        db,
        user_id=current_admin.id,
        action="ml_report_unqueue",
        resource=str(report_id),
        purpose="Remove report from training review queue",
    )
    db.commit()
    return None


@router.post("/ml/datasets/from-review-queue", status_code=status.HTTP_201_CREATED)
def admin_create_dataset_from_review_queue(
    payload: MlReviewQueueDatasetRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    result = MlOpsService(db).create_dataset_from_review_queue(name=payload.name, admin=current_admin)
    record_access(
        db,
        user_id=current_admin.id,
        action="ml_dataset_from_review_queue",
        resource=str(result["id"]),
        purpose="Create training dataset from persisted human-reviewed reports",
    )
    db.commit()
    return result


@router.post("/ml/datasets/seed-builtin", status_code=status.HTTP_201_CREATED)
def admin_seed_builtin_dataset(
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    result = MlOpsService(db).seed_builtin(current_admin)
    record_access(
        db,
        user_id=current_admin.id,
        action="ml_dataset_seed",
        resource=str(result["id"]),
        purpose="Admin ML builtin seed",
    )
    db.commit()
    return result
