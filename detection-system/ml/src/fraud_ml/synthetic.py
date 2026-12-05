"""Synthetic, reproducible training data. Used until real labelled data is wired in."""

from __future__ import annotations

import numpy as np
import pandas as pd

from fraud_ml.features import CHANNELS, FEATURE_COLUMNS, LABEL_COLUMN


def generate(n_rows: int, fraud_rate: float, seed: int) -> pd.DataFrame:
    """Generate ``n_rows`` transactions; fraudulent ones skew towards high amounts, high velocity,
    new devices, foreign countries and young accounts. About 10% of account fields are missing."""
    if not 0 < fraud_rate < 1:
        raise ValueError("fraud_rate must be between 0 and 1")
    rng = np.random.default_rng(seed)
    is_fraud = rng.random(n_rows) < fraud_rate
    nf = int(is_fraud.sum())
    nl = n_rows - nf

    def mix(legit: np.ndarray, fraud: np.ndarray) -> np.ndarray:
        out = np.empty(n_rows, dtype=float)
        out[~is_fraud] = legit
        out[is_fraud] = fraud
        return out

    amount = mix(rng.lognormal(3.5, 1.0, nl), rng.lognormal(5.5, 1.2, nf)).round(2)
    count_1h = mix(rng.poisson(0.5, nl), rng.poisson(4.0, nf))
    count_24h = count_1h + mix(rng.poisson(3.0, nl), rng.poisson(10.0, nf))
    sum_24h = (count_24h * mix(rng.lognormal(3.5, 0.8, nl), rng.lognormal(5.0, 1.0, nf))).round(2)
    new_device = mix(rng.random(nl) < 0.1, rng.random(nf) < 0.7)
    foreign = mix(rng.random(nl) < 0.05, rng.random(nf) < 0.45)
    age = mix(rng.integers(30, 3000, nl), rng.integers(0, 60, nf))
    channel = rng.choice(CHANNELS, n_rows, p=[0.5, 0.35, 0.1, 0.05])

    frame = pd.DataFrame(
        {
            "amount": amount,
            "txn_count_1h": count_1h,
            "txn_count_24h": count_24h,
            "amount_sum_24h": sum_24h,
            "is_new_device": new_device,
            "is_foreign_country": foreign,
            "account_age_days": age,
            "channel": channel,
        }
    )
    missing = rng.random(n_rows) < 0.1
    frame.loc[missing, ["is_foreign_country", "account_age_days"]] = np.nan
    frame[LABEL_COLUMN] = is_fraud.astype(int)
    return frame[[*FEATURE_COLUMNS, LABEL_COLUMN]]
