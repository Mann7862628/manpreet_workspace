"""Loads the fraud model from the MLflow registry (prod) or a local artifact (dev only)."""

from __future__ import annotations

import logging
from dataclasses import dataclass
from typing import Any, Protocol

import joblib

from model_service.config import Settings
from model_service.features import FEATURE_COLUMNS

log = logging.getLogger(__name__)


class Predictor(Protocol):
    def predict_proba(self, x: Any) -> Any: ...


@dataclass(frozen=True)
class LoadedModel:
    predictor: Predictor
    version: str
    feature_names: tuple[str, ...]


def load_model(settings: Settings) -> LoadedModel | None:
    """Return the configured model, or None if none can be loaded (the service then answers 503
    and scoring-service falls back to rules-only)."""
    try:
        if settings.model_uri:
            return _load_from_registry(settings.model_uri)
        if settings.model_path:
            if not settings.is_dev:
                log.error("MODEL_PATH is only allowed with APP_ENV=dev; set MODEL_URI instead")
                return None
            return load_local_artifact(settings.model_path)
    except Exception:
        log.exception("Failed to load model")
        return None
    log.warning("No MODEL_URI or MODEL_PATH configured; running without a model")
    return None


def load_local_artifact(path: str) -> LoadedModel:
    """Artifact written by ``fraud_ml.train``: a dict with model, version and feature_names."""
    artifact = joblib.load(path)
    names = tuple(artifact["feature_names"])
    _check_features(names)
    return LoadedModel(
        predictor=artifact["model"], version=str(artifact["version"]), feature_names=names
    )


def _load_from_registry(uri: str) -> LoadedModel:
    import mlflow.sklearn  # optional dependency: `uv sync --extra registry`

    model = mlflow.sklearn.load_model(uri)
    names = tuple(getattr(model, "feature_names_in_", FEATURE_COLUMNS))
    _check_features(names)
    return LoadedModel(
        predictor=model, version=uri.removeprefix("models:/").replace("/", ":"), feature_names=names
    )


def _check_features(names: tuple[str, ...]) -> None:
    unknown = set(names) - set(FEATURE_COLUMNS)
    if unknown:
        raise ValueError(f"model was trained on features outside the contract: {sorted(unknown)}")
