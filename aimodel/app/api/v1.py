from fastapi import APIRouter, Depends, File, UploadFile
from pydantic import BaseModel

from app.core.security import require_internal_token
from app.schemas.estimate import CanonicalEstimate, ExtractResponse, MatchResponse
from app.services.extract import extract_bytes
from app.services.generate import assistant_answer, generate_from_prompt
from app.services.matching import match_items, normalize_estimate

router = APIRouter(prefix="/v1", dependencies=[Depends(require_internal_token)])


class NormalizeRequest(BaseModel):
    estimate: CanonicalEstimate


class MatchRequest(BaseModel):
    left: CanonicalEstimate
    right: CanonicalEstimate


class GenerateRequest(BaseModel):
    prompt: str


class AssistantRequest(BaseModel):
    question: str
    comparison: dict


class EmbedRequest(BaseModel):
    texts: list[str]


@router.post("/extract", response_model=ExtractResponse)
async def extract(file: UploadFile = File(...)) -> ExtractResponse:
    content = await file.read()
    return extract_bytes(file.filename or "upload.bin", content, file.content_type or "application/octet-stream")


@router.post("/normalize")
def normalize(body: NormalizeRequest) -> dict:
    return {"estimate": normalize_estimate(body.estimate)}


@router.post("/match", response_model=MatchResponse)
def match(body: MatchRequest) -> MatchResponse:
    return match_items(body.left.items, body.right.items)


@router.post("/analyze")
def analyze(body: dict) -> dict:
    # Analysis scoring is authoritative in the Spring backend. This endpoint
    # returns narrative hints strictly from provided comparison facts.
    return {
        "notes": [
            "Do not invent prices, warranties, or taxes.",
            "Use CONFIRMED / ESTIMATED / NOT_PROVIDED / REQUIRES_VERIFICATION labels from the payload.",
        ],
        "inputKeys": sorted(body.keys()),
    }


@router.post("/generate-estimate")
def generate(body: GenerateRequest) -> dict:
    return {"estimate": generate_from_prompt(body.prompt)}


@router.post("/embed")
def embed(body: EmbedRequest) -> dict:
    vectors = []
    for text in body.texts[:64]:
        vec = [0.0] * 8
        for i, ch in enumerate(text.lower()[:64]):
            vec[i % 8] += (ord(ch) % 13) / 13.0
        vectors.append(vec)
    return {"vectors": vectors, "model": "hash-embed-v1"}


@router.post("/assistant")
def assistant(body: AssistantRequest) -> dict:
    return assistant_answer(body.question, body.comparison)
