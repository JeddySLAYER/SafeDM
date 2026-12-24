
from fastapi import APIRouter, Depends, status
from sqlalchemy.orm import Session

from app.core.database import get_db
from app.core.deps import get_current_admin
from app.models import User
from app.schemas.ml_ops import (
    MlArtifactReviewRequest,
    MlTrainStartRequest,
    MlTryMessageRequest,
)
from app.services.audit_service import record_access
from app.services.ml_ops_service import MlOpsService


# Domain router: kept separate so admin modules stay small and reviewable.

router = APIRouter(prefix="/admin", tags=["admin"])

@router.get("/ml/runs")
def admin_list_train_runs(
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return {"items": MlOpsService(db).list_runs()}


@router.get("/ml/runs/{run_id}")
def admin_get_train_run(
    run_id: int,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    _ = current_admin
    return MlOpsService(db).get_run(run_id)


@router.delete("/ml/runs/{run_id}")
def admin_delete_ml_run(
    run_id: int,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    service = MlOpsService(db)
    files = service.delete_run(run_id)
    record_access(
        db,
        user_id=current_admin.id,
        action="ml_train_run_delete",
        resource=str(run_id),
        purpose="Delete training run and local artifacts",
    )
    db.commit()
    service.remove_training_files(files)
    return {"ok": True, "deleted_run_id": run_id, "deleted_artifact_count": len(files)}


@router.post("/ml/runs", status_code=status.HTTP_201_CREATED)
def admin_start_train_run(
    payload: MlTrainStartRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    result = MlOpsService(db).start_train(
        dataset_id=payload.dataset_id,
        admin=current_admin,
        promote_canary=payload.promote_canary,
    )
    record_access(
        db,
        user_id=current_admin.id,
        action="ml_train_run",
        resource=str(result["id"]),
        purpose="Admin ML train job",
    )
    db.commit()
    return result


@router.post("/ml/runs/{run_id}/promote")
def admin_promote_train_run(
    run_id: int,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    result = MlOpsService(db).promote_run(run_id)
    record_access(
        db,
        user_id=current_admin.id,
        action="ml_promote_canary",
        resource=str(run_id),
        purpose="Promote trained patch to canary manifest",
    )
    db.commit()
    return result


@router.post("/ml/try")
def admin_try_ml_message(
    payload: MlTryMessageRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    result = MlOpsService(db).try_message(payload.message, run_id=payload.run_id)
    record_access(
        db,
        user_id=current_admin.id,
        action="ml_try_message",
        resource=str(payload.run_id) if payload.run_id is not None else "manifest",
        purpose="Admin local patch score",
    )
    db.commit()
    return result


@router.put("/ml/runs/{run_id}/review")
def admin_review_train_run(
    run_id: int,
    payload: MlArtifactReviewRequest,
    current_admin: User = Depends(get_current_admin),
    db: Session = Depends(get_db),
):
    result = MlOpsService(db).review_run(
        run_id,
        status_value=payload.status,
        note=payload.note,
        admin=current_admin,
    )
    record_access(db, user_id=current_admin.id, action="ml_review_train_run", resource=str(run_id), purpose=f"ML run review: {payload.status}")
    db.commit()
    return result
