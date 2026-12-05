"""Feature columns. Must match contracts/openapi/model-service.v1.yaml (Features)."""

from __future__ import annotations

NUMERIC_COLUMNS: tuple[str, ...] = (
    "amount",
    "txn_count_1h",
    "txn_count_24h",
    "amount_sum_24h",
    "is_new_device",
    "is_foreign_country",
    "account_age_days",
)
CATEGORICAL_COLUMNS: tuple[str, ...] = ("channel",)
FEATURE_COLUMNS: tuple[str, ...] = NUMERIC_COLUMNS + CATEGORICAL_COLUMNS
LABEL_COLUMN = "is_fraud"
CHANNELS: tuple[str, ...] = ("WEB", "MOBILE", "POS", "OTHER")
