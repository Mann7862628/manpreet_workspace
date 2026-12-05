from __future__ import annotations

import json
from pathlib import Path

import joblib
import pytest

from fraud_ml.features import FEATURE_COLUMNS
from fraud_ml.train import config_hash, run


def small_config() -> dict[str, object]:
    return {
        "seed": 7,
        "data": {"source": "synthetic", "snapshot_id": "test", "n_rows": 4000, "fraud_rate": 0.05},
        "split": {"test_size": 0.25},
        "model": {"max_iter": 50},
        "evaluation": {"threshold": 0.5},
        "output_dir": "artifacts",
        "mlflow": {"experiment": "x", "registered_model_name": "x"},
    }


def test_training_writes_artifact_and_beats_base_rate(
    tmp_path: Path, monkeypatch: pytest.MonkeyPatch
) -> None:
    monkeypatch.delenv("MLFLOW_TRACKING_URI", raising=False)

    result = run(small_config(), base_dir=tmp_path)

    artifact = joblib.load(tmp_path / "artifacts" / "model.joblib")
    assert artifact["feature_names"] == list(FEATURE_COLUMNS)
    assert artifact["version"] == result["version"]
    metrics = json.loads((tmp_path / "artifacts" / "metrics.json").read_text(encoding="utf-8"))
    assert metrics["pr_auc"] > 3 * metrics["base_rate"]


def test_same_config_gives_same_version() -> None:
    assert config_hash(small_config()) == config_hash(small_config())


def test_non_synthetic_source_is_not_implemented(tmp_path: Path) -> None:
    config = small_config()
    config["data"] = {**config["data"], "source": "warehouse"}  # type: ignore[dict-item]

    with pytest.raises(NotImplementedError):
        run(config, base_dir=tmp_path)
