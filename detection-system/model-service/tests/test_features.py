from __future__ import annotations

import math

from model_service.features import FEATURE_COLUMNS, to_frame
from model_service.schemas import Channel, Features


def test_frame_follows_contract_order_and_encodes_missing_as_nan() -> None:
    f = Features(
        amount="10.5000",
        txn_count_1h=1,
        txn_count_24h=2,
        amount_sum_24h="0",
        is_new_device=False,
        is_foreign_country=None,
        account_age_days=None,
        channel=Channel.POS,
    )

    frame = to_frame(f)

    assert tuple(frame.columns) == FEATURE_COLUMNS
    row = frame.iloc[0]
    assert row["amount"] == 10.5
    assert row["is_new_device"] == 0
    assert math.isnan(row["is_foreign_country"])
    assert math.isnan(row["account_age_days"])
    assert row["channel"] == "POS"


def test_contract_columns_match_schema_fields() -> None:
    assert set(FEATURE_COLUMNS) == set(Features.model_fields)
