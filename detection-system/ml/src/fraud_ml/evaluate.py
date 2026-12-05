"""Evaluation metrics reported for every model: precision/recall at threshold and PR-AUC."""

from __future__ import annotations

from typing import Any

import numpy as np
from sklearn.metrics import average_precision_score, precision_score, recall_score


def evaluate(y_true: Any, scores: Any, threshold: float) -> dict[str, float]:
    y = np.asarray(y_true)
    s = np.asarray(scores)
    pred = (s >= threshold).astype(int)
    return {
        "pr_auc": float(average_precision_score(y, s)),
        "precision_at_threshold": float(precision_score(y, pred, zero_division=0)),
        "recall_at_threshold": float(recall_score(y, pred, zero_division=0)),
        "threshold": float(threshold),
        "base_rate": float(y.mean()),
    }
