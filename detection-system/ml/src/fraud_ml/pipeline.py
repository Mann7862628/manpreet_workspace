"""Model pipeline definition."""

from __future__ import annotations

from typing import Any

from sklearn.compose import ColumnTransformer
from sklearn.ensemble import HistGradientBoostingClassifier
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import OneHotEncoder

from fraud_ml.features import CATEGORICAL_COLUMNS, NUMERIC_COLUMNS


def build_pipeline(params: dict[str, Any], seed: int) -> Pipeline:
    """Gradient boosting over numeric features plus one-hot channel. NaN is handled natively.

    Default (confirm): CLAUDE.md lists XGBoost/LightGBM; scikit-learn's HistGradientBoosting is used
    to start with to keep dependencies small. Swap the estimator here if the team prefers.
    """
    pre = ColumnTransformer(
        [
            ("num", "passthrough", list(NUMERIC_COLUMNS)),
            ("cat", OneHotEncoder(handle_unknown="ignore"), list(CATEGORICAL_COLUMNS)),
        ]
    )
    clf = HistGradientBoostingClassifier(random_state=seed, class_weight="balanced", **params)
    return Pipeline([("pre", pre), ("clf", clf)])
