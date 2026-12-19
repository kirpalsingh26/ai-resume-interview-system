from app.core.config import settings
from app.schemas.estimate import CanonicalEstimate, ModelMeta
from app.services.extract import _normalize_name
from app.services.matching import similarity


def generate_from_prompt(prompt: str) -> CanonicalEstimate:
    """Structure-only generation. Prices are not invented."""
    text = prompt.lower()
    qty = 1
    for token in prompt.split():
        if token.isdigit():
            qty = int(token)
            break
    items = []
    if "ac" in text or "air condition" in text:
        items.append(_item(f"Split AC installation x{qty}", qty, "set"))
        if "copper" in text or "piping" in text:
            items.append(_item("Copper piping", 1, "lot"))
        if "transport" in text:
            items.append(_item("Transportation", 1, "trip"))
        if "service" in text or "amc" in text:
            items.append(_item("One-year service", 1, "year"))
    if not items:
        items.append(_item(prompt[:180] or "Custom service", qty, "job"))
    estimate = CanonicalEstimate(
        items=items,
        currency="INR",
        overall_confidence=0.4,
        warnings=["Unit prices were not taken from a confirmed price list. Backend totals stay zero until you enter rates."],
    )
    return estimate


def assistant_answer(question: str, comparison: dict) -> dict:
    q = question.lower()
    recs = comparison.get("recommendations") or {}
    scores = comparison.get("scores") or []
    estimates = comparison.get("estimates") or []
    if "warranty" in q:
        rows = [(e.get("vendorName"), e.get("warranty") or "Not provided in estimate") for e in estimates]
        best = max(rows, key=lambda r: len(str(r[1])), default=(None, "Not provided in estimate"))
        return _reply(f"Warranty details on file: {rows}. Longest recorded warranty text is from {best[0]}.", False)
    if "missing" in q:
        missing = comparison.get("missingItems") or []
        return _reply("Missing items: " + ("; ".join(map(str, missing)) or "None recorded."), False)
    if "risk" in q:
        risks = comparison.get("risks") or []
        return _reply("Highest recorded risks: " + ("; ".join(r.get("summary", str(r)) for r in risks[:5]) or "No risks recorded."), False)
    if "cost" in q or "actually" in q:
        costs = [(e.get("vendorName"), e.get("realCost"), e.get("quotedTotal")) for e in estimates]
        return _reply(f"Quoted vs estimated real cost: {costs}. Missing charges are not treated as zero.", False)
    if "cheapest" in q or "best value" in q:
        best = recs.get("bestOverallValue") or recs.get("cheapest")
        return _reply(str(best or "Run analysis first. Recommendations are computed from comparison data only."), False)
    if "why" in q:
        best = recs.get("bestOverallValue")
        return _reply(str(best or "No recommendation is available yet."), False)
    names = [e.get("vendorName") for e in estimates]
    return _reply(
        f"I can only use this comparison. Vendors on file: {names}. Scores: {scores}. Ask about warranty, cost, risk, or missing items.",
        False,
    )


def _item(name: str, qty: int, unit: str):
    from decimal import Decimal
    from app.schemas.estimate import EstimateItem

    return EstimateItem(
        name=name,
        original_name=name,
        normalized_name=_normalize_name(name),
        quantity=Decimal(qty),
        unit=unit,
        unit_price=None,
        total=None,
        confidence=0.4,
    )


def _reply(text: str, invented: bool) -> dict:
    return {
        "answer": text,
        "grounded": not invented,
        "meta": ModelMeta(model_name="estimate-assistant", model_version=settings.model_version).model_dump(),
    }
