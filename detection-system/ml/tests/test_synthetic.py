from __future__ import annotations

import pandas as pd
import pytest

from fraud_ml import synthetic
from fraud_ml.features import FEATURE_COLUMNS, LABEL_COLUMN


def test_generation_is_reproducible_for_a_seed() -> None:
    a = synthetic.generate(1000, 0.05, seed=1)
    b = synthetic.generate(1000, 0.05, seed=1)

    pd.testing.assert_frame_equal(a, b)


def test_columns_and_fraud_rate() -> None:
    frame = synthetic.generate(20000, 0.05, seed=3)

    assert list(frame.columns) == [*FEATURE_COLUMNS, LABEL_COLUMN]
    assert 0.04 < frame[LABEL_COLUMN].mean() < 0.06
    assert frame["amount"].min() >= 0
    assert frame["account_age_days"].isna().any()


def test_invalid_fraud_rate_is_rejected() -> None:
    with pytest.raises(ValueError):
        synthetic.generate(10, 0.0, seed=1)
