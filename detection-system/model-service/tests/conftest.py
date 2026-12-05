"""Test fixtures. Uses a tiny model trained on synthetic data; no real customer data."""

from __future__ import annotations

import numpy as np
import pandas as pd
import pytest
from fastapi.testclient import TestClient
from sklearn.compose import ColumnTransformer
from sklearn.ensemble import HistGradientBoostingClassifier
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import OneHotEncoder

from model_service.features import FEATURE_COLUMNS
from model_service.main import create_app
from model_service.model_loader import LoadedModel


def _tiny_model() -> Pipeline:
    rng = np.random.default_rng(7)
    n = 400
    frame = pd.DataFrame(
        {
            "amount": rng.uniform(1, 5000, n),
            "txn_count_1h": rng.integers(0, 10, n),
            "txn_count_24h": rng.integers(0, 30, n),
            "amount_sum_24h": rng.uniform(0, 10000, n),
            "is_new_device": rng.integers(0, 2, n),
            "is_foreign_country": rng.choice([0.0, 1.0, np.nan], n),
            "account_age_days": rng.choice([1.0, 30.0, 400.0, np.nan], n),
            "channel": rng.choice(["WEB", "MOBILE", "POS", "OTHER"], n),
        }
    )[list(FEATURE_COLUMNS)]
    y = ((frame["amount"] > 3000) & (frame["is_new_device"] == 1)).astype(int)
    numeric = [c for c in FEATURE_COLUMNS if c != "channel"]
    pre = ColumnTransformer(
        [
            ("num", "passthrough", numeric),
            ("cat", OneHotEncoder(handle_unknown="ignore"), ["channel"]),
        ]
    )
    model = Pipeline([("pre", pre), ("clf", HistGradientBoostingClassifier(random_state=7))])
    model.fit(frame, y)
    return model


@pytest.fixture(scope="session")
def loaded_model() -> LoadedModel:
    return LoadedModel(
        predictor=_tiny_model(), version="test-model:1", feature_names=FEATURE_COLUMNS
    )


@pytest.fixture
def client(loaded_model: LoadedModel) -> TestClient:
    with TestClient(create_app(model=loaded_model)) as c:
        yield c  # type: ignore[misc]
