"""Runtime settings, read from environment variables."""

from __future__ import annotations

import os
from dataclasses import dataclass


@dataclass(frozen=True)
class Settings:
    """Where to load the model from.

    - ``model_uri``: MLflow registry URI (e.g. ``models:/fraud-model/3``). The production path.
    - ``model_path``: local joblib artifact from ``ml/``. Only honoured when ``app_env == "dev"``;
      production never loads models from a local path (CLAUDE.md).
    """

    app_env: str
    model_uri: str | None
    model_path: str | None

    @property
    def is_dev(self) -> bool:
        return self.app_env == "dev"

    @classmethod
    def from_env(cls) -> Settings:
        return cls(
            app_env=os.environ.get("APP_ENV", "prod").strip().lower(),
            model_uri=os.environ.get("MODEL_URI") or None,
            model_path=os.environ.get("MODEL_PATH") or None,
        )
