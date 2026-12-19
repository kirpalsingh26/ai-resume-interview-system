from datetime import datetime, timezone
from decimal import Decimal
from typing import Any, Literal

from pydantic import BaseModel, ConfigDict, Field, field_validator


ValueProvenance = Literal["CONFIRMED", "ESTIMATED", "NOT_PROVIDED", "REQUIRES_VERIFICATION"]


class FieldEvidence(BaseModel):
    field: str
    value: Any
    confidence: float = Field(ge=0, le=1)
    source: str | None = None
    original_text: str | None = None
    provenance: ValueProvenance = "REQUIRES_VERIFICATION"


class EstimateItem(BaseModel):
    model_config = ConfigDict(extra="forbid")

    name: str = ""
    description: str = ""
    category: str = ""
    quantity: Decimal = Decimal("1")
    unit: str = ""
    unit_price: Decimal | None = None
    discount: Decimal | None = None
    tax_rate: Decimal | None = None
    tax_amount: Decimal | None = None
    total: Decimal | None = None
    brand: str = ""
    model: str = ""
    specifications: dict[str, Any] = Field(default_factory=dict)
    original_name: str = ""
    normalized_name: str = ""
    confidence: float = 0.5


class Party(BaseModel):
    name: str = ""
    contact: str = ""
    email: str = ""


class CanonicalEstimate(BaseModel):
    model_config = ConfigDict(extra="forbid")

    estimate_number: str = ""
    company: Party = Field(default_factory=Party)
    customer: Party = Field(default_factory=Party)
    date: str = ""
    valid_until: str = ""
    currency: str = "INR"
    items: list[EstimateItem] = Field(default_factory=list)
    subtotal: Decimal | None = None
    discount: Decimal | None = None
    tax: Decimal | None = None
    installation: Decimal | None = None
    transportation: Decimal | None = None
    other_charges: Decimal | None = None
    grand_total: Decimal | None = None
    warranty: str = ""
    support: str = ""
    delivery: str = ""
    payment_terms: str = ""
    terms_and_conditions: str = ""
    evidence: list[FieldEvidence] = Field(default_factory=list)
    overall_confidence: float = 0.5
    warnings: list[str] = Field(default_factory=list)

    @field_validator("currency")
    @classmethod
    def currency_ok(cls, value: str) -> str:
        return (value or "INR")[:3].upper()


class ModelMeta(BaseModel):
    model_name: str
    model_version: str
    adapter_version: str | None = None
    prompt_version: str | None = "extract-rules-v1"
    dataset_version: str | None = None
    timestamp: str = Field(default_factory=lambda: datetime.now(timezone.utc).isoformat())


class ExtractResponse(BaseModel):
    estimate: CanonicalEstimate
    raw_text: str
    meta: ModelMeta


class MatchPair(BaseModel):
    left_index: int
    right_index: int
    match_score: float
    reasons: list[str]


class MatchResponse(BaseModel):
    pairs: list[MatchPair]
    unmatched_left: list[int]
    unmatched_right: list[int]
    meta: ModelMeta
