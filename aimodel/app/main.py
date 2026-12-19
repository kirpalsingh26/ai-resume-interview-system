from fastapi import FastAPI

from app.api.health import router as health_router
from app.api.v1 import router as v1_router
from app.core.config import settings

app = FastAPI(title="EstimateAI Model Service", version="0.1.0")
app.include_router(health_router, prefix="/internal")
app.include_router(v1_router)


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "UP", "service": "estimateai-aimodel"}


@app.get("/ready")
def ready() -> dict[str, str]:
    return {"status": "READY", "service": "estimateai-aimodel", "modelVersion": settings.model_version}
