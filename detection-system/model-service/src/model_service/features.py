"""Turns a validated feature payload into the model's input frame."""

from __future__ import annotations

import math
from decimal import Decimal

import pandas as pd

from model_service.schemas import Features

# Column order of the shared feature contract (contracts/openapi/model-service.v1.yaml).
FEATURE_COLUMNS: tuple[str, ...] = (
    "amount",
    "txn_count_1h",
    "txn_count_24h",
    "amount_sum_24h",
    "is_new_device",
    "is_foreign_country",
    "account_age_days",
    "channel",
)


def to_frame(features: Features, columns: tuple[str, ...] = FEATURE_COLUMNS) -> pd.DataFrame:
    """Build a one-row frame in the column order the model was trained on.

    Money is converted to float here only because the estimator needs numeric input; it is never
    stored or returned as float. Booleans become 0/1 and missing values become NaN, which the
    gradient-boosting model handles natively.
    """
    row: dict[str, object] = {
        "amount": float(Decimal(features.amount)),
        "txn_count_1h": features.txn_count_1h,
        "txn_count_24h": features.txn_count_24h,
        "amount_sum_24h": float(Decimal(features.amount_sum_24h)),
        "is_new_device": int(features.is_new_device),
        "is_foreign_country": (
            math.nan if features.is_foreign_country is None else int(features.is_foreign_country)
        ),
        "account_age_days": (
            math.nan if features.account_age_days is None else features.account_age_days
        ),
        "channel": features.channel.value,
    }
    missing = [c for c in columns if c not in row]
    if missing:
        raise ValueError(f"model expects features not in the contract: {missing}")
    return pd.DataFrame([[row[c] for c in columns]], columns=list(columns))
