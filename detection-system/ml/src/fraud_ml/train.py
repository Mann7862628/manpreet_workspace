"""Train, evaluate and save the fraud model.

    uv run python -m fraud_ml.train --config configs/train.yaml

Writes ``<output_dir>/model.joblib`` and ``metrics.json``. If MLFLOW_TRACKING_URI is set and the
``tracking`` extra is installed, the run, metrics and model are logged and the model registered.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import logging
import os
from pathlib import Path
from typing import Any

import joblib
import yaml
from sklearn.model_selection import train_test_split

from fraud_ml import synthetic
from fraud_ml.evaluate import evaluate
from fraud_ml.features import FEATURE_COLUMNS, LABEL_COLUMN
from fraud_ml.pipeline import build_pipeline

log = logging.getLogger(__name__)


def load_config(path: str | Path) -> dict[str, Any]:
    with open(path, encoding="utf-8") as fh:
        config: dict[str, Any] = yaml.safe_load(fh)
    return config


def config_hash(config: dict[str, Any]) -> str:
    return hashlib.sha256(json.dumps(config, sort_keys=True).encode()).hexdigest()[:8]


def run(config: dict[str, Any], base_dir: Path = Path()) -> dict[str, Any]:
    seed = int(config["seed"])
    data_cfg = config["data"]
    if data_cfg["source"] != "synthetic":
        raise NotImplementedError("Only synthetic data is wired in so far (TODO: labelled data)")
    frame = synthetic.generate(int(data_cfg["n_rows"]), float(data_cfg["fraud_rate"]), seed)

    x = frame[list(FEATURE_COLUMNS)]
    y = frame[LABEL_COLUMN]
    x_train, x_test, y_train, y_test = train_test_split(
        x, y, test_size=float(config["split"]["test_size"]), stratify=y, random_state=seed
    )
    model = build_pipeline(dict(config["model"]), seed)
    model.fit(x_train, y_train)
    metrics = evaluate(
        y_test, model.predict_proba(x_test)[:, 1], float(config["evaluation"]["threshold"])
    )

    version = f"local-{data_cfg['snapshot_id']}-{config_hash(config)}"
    out = base_dir / config["output_dir"]
    out.mkdir(parents=True, exist_ok=True)
    joblib.dump(
        {
            "model": model,
            "version": version,
            "feature_names": list(FEATURE_COLUMNS),
            "metrics": metrics,
        },
        out / "model.joblib",
    )
    (out / "metrics.json").write_text(
        json.dumps({"version": version, **metrics}, indent=2), encoding="utf-8"
    )
    log.info("Trained %s: %s", version, metrics)

    result: dict[str, Any] = {"version": version, "metrics": metrics, "artifact": str(out)}
    if os.environ.get("MLFLOW_TRACKING_URI"):
        result["mlflow_run_id"] = _log_to_mlflow(config, model, metrics, x_train)
    return result


def _log_to_mlflow(
    config: dict[str, Any], model: Any, metrics: dict[str, float], x_sample: Any
) -> str:
    import mlflow  # optional dependency: `uv sync --extra tracking`
    import mlflow.sklearn

    mlflow.set_experiment(config["mlflow"]["experiment"])
    with mlflow.start_run() as active:
        mlflow.log_params(
            {
                "seed": config["seed"],
                "snapshot_id": config["data"]["snapshot_id"],
                **{f"model.{k}": v for k, v in config["model"].items()},
            }
        )
        mlflow.log_metrics(metrics)
        mlflow.log_dict(config, "train_config.yaml")
        mlflow.sklearn.log_model(
            model,
            name="model",
            input_example=x_sample.head(5),
            registered_model_name=config["mlflow"]["registered_model_name"],
        )
        run_id: str = active.info.run_id
    return run_id


def main() -> None:
    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
    parser = argparse.ArgumentParser(description="Train the fraud model")
    parser.add_argument("--config", required=True, help="path to a training config YAML")
    args = parser.parse_args()
    result = run(load_config(args.config))
    print(json.dumps(result, indent=2))


if __name__ == "__main__":
    main()
