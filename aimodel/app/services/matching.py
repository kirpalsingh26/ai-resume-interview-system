from __future__ import annotations

import math
import re
from collections import Counter

from app.core.config import settings
from app.schemas.estimate import CanonicalEstimate, EstimateItem, MatchPair, MatchResponse, ModelMeta
from app.services.extract import _normalize_name


def normalize_estimate(estimate: CanonicalEstimate) -> CanonicalEstimate:
    for item in estimate.items:
        item.original_name = item.original_name or item.name
        item.normalized_name = _normalize_name(item.name or item.original_name)
        item.brand = item.brand or _brand(item.normalized_name)
        item.model = item.model or _model(item.name)
    return estimate


def match_items(left: list[EstimateItem], right: list[EstimateItem]) -> MatchResponse:
    used_right: set[int] = set()
    pairs: list[MatchPair] = []
    for i, a in enumerate(left):
        best_j, best, reasons = -1, 0.0, []
        for j, b in enumerate(right):
            if j in used_right:
                continue
            score, why = similarity(a, b)
            if score > best:
                best, best_j, reasons = score, j, why
        if best_j >= 0 and best >= 0.55:
            used_right.add(best_j)
            pairs.append(MatchPair(left_index=i, right_index=best_j, match_score=round(best, 4), reasons=reasons))
    unmatched_left = [i for i in range(len(left)) if all(p.left_index != i for p in pairs)]
    unmatched_right = [j for j in range(len(right)) if j not in used_right]
    return MatchResponse(
        pairs=pairs,
        unmatched_left=unmatched_left,
        unmatched_right=unmatched_right,
        meta=ModelMeta(model_name="estimate-matcher", model_version="estimate-matcher-v2.1"),
    )


def similarity(left: EstimateItem, right: EstimateItem) -> tuple[float, list[str]]:
    a = _normalize_name(left.normalized_name or left.name)
    b = _normalize_name(right.normalized_name or right.name)
    token = _cosine(_ngrams(a), _ngrams(b))
    reasons = [f"lexical={token:.2f}"]
    score = token * 0.55
    brand_a, brand_b = _brand(a), _brand(b)
    if brand_a and brand_b and brand_a == brand_b:
        score += 0.18
        reasons.append("brand")
    cap_a, cap_b = _capacity(a), _capacity(b)
    if cap_a and cap_b:
        if cap_a == cap_b:
            score += 0.15
            reasons.append("capacity")
        else:
            score -= 0.2
            reasons.append("capacity-mismatch")
    star_a, star_b = _stars(a), _stars(b)
    if star_a and star_b:
        if star_a == star_b:
            score += 0.08
            reasons.append("rating")
        else:
            score -= 0.12
            reasons.append("rating-mismatch")
    return max(0.0, min(score, 0.99)), reasons


def _brand(text: str) -> str:
    for brand in ["samsung", "lg", "daikin", "voltas", "hitachi", "carrier", "bluestar", "blue star", "whirlpool", "haier"]:
        if brand in text:
            return brand
    return ""


def _capacity(text: str) -> str:
    match = re.search(r"(\d+(?:\.\d+)?)\s*(?:ton|t)\b", text)
    return match.group(1) if match else ""


def _stars(text: str) -> str:
    match = re.search(r"(\d)\s*star", text)
    return match.group(1) if match else ""


def _model(text: str) -> str:
    match = re.search(r"\b([A-Z0-9]{3,}[-/][A-Z0-9-]{2,})\b", text)
    return match.group(1) if match else ""


def _ngrams(text: str) -> Counter:
    compact = re.sub(r"[^a-z0-9]+", " ", text)
    grams: list[str] = []
    for token in compact.split():
        padded = f" {token} "
        grams.extend(padded[i : i + 3] for i in range(len(padded) - 2))
    return Counter(grams)


def _cosine(a: Counter, b: Counter) -> float:
    if not a or not b:
        return 0.0
    dot = sum(a[k] * b[k] for k in a.keys() & b.keys())
    na = math.sqrt(sum(v * v for v in a.values()))
    nb = math.sqrt(sum(v * v for v in b.values()))
    if na == 0 or nb == 0:
        return 0.0
    return dot / (na * nb)
