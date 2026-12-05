from __future__ import annotations

import pytest

from fraud_ml.evaluate import evaluate


def test_metrics_at_threshold() -> None:
    m = evaluate([0, 0, 1, 1], [0.1, 0.6, 0.4, 0.9], threshold=0.5)

    assert m["precision_at_threshold"] == pytest.approx(0.5)
    assert m["recall_at_threshold"] == pytest.approx(0.5)
    assert m["base_rate"] == pytest.approx(0.5)
    assert 0.0 <= m["pr_auc"] <= 1.0


def test_threshold_is_inclusive() -> None:
    m = evaluate([1], [0.5], threshold=0.5)

    assert m["recall_at_threshold"] == 1.0
