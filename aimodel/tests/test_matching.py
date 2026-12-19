from app.services.matching import similarity
from app.schemas.estimate import EstimateItem


def test_similar_ac_units_score_high() -> None:
    a = EstimateItem(name="Samsung 1.5 Ton 5 Star Split AC")
    b = EstimateItem(name="Samsung 1.5T 5-Star Split Air Conditioner")
    score, _ = similarity(a, b)
    assert score >= 0.8


def test_different_capacity_scores_lower() -> None:
    a = EstimateItem(name="Samsung 1.5 Ton 5 Star Split AC")
    b = EstimateItem(name="Samsung 1 Ton 3 Star AC")
    score, _ = similarity(a, b)
    assert score < 0.8
