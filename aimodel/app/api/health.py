from fastapi import APIRouter, Depends

from app.core.config import settings
from app.core.security import require_internal_token

router = APIRouter(dependencies=[Depends(require_internal_token)])


@router.get("/ready")
def ready() -> dict[str, str]:
    return {"status": "READY", "service": "estimateai-aimodel", "modelVersion": settings.model_version}
