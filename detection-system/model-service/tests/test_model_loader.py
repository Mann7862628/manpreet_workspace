from __future__ import annotations

from pathlib import Path

import joblib
import pytest

from model_service.config import Settings
from model_service.features import FEATURE_COLUMNS
from model_service.model_loader import LoadedModel, load_local_artifact, load_model


def _write_artifact(tmp_path: Path, model: LoadedModel, names: tuple[str, ...]) -> Path:
    path = tmp_path / "model.joblib"
    joblib.dump(
        {"model": model.predictor, "version": "local-abc", "feature_names": list(names)}, path
    )
    return path


def test_local_artifact_loads_in_dev(tmp_path: Path, loaded_model: LoadedModel) -> None:
    path = _write_artifact(tmp_path, loaded_model, FEATURE_COLUMNS)

    model = load_model(Settings(app_env="dev", model_uri=None, model_path=str(path)))

    assert model is not None
    assert model.version == "local-abc"
    assert model.feature_names == FEATURE_COLUMNS


def test_local_artifact_is_refused_outside_dev(tmp_path: Path, loaded_model: LoadedModel) -> None:
    path = _write_artifact(tmp_path, loaded_model, FEATURE_COLUMNS)

    assert load_model(Settings(app_env="prod", model_uri=None, model_path=str(path))) is None


def test_artifact_with_features_outside_contract_is_rejected(
    tmp_path: Path, loaded_model: LoadedModel
) -> None:
    path = _write_artifact(tmp_path, loaded_model, (*FEATURE_COLUMNS, "card_number"))

    with pytest.raises(ValueError, match="outside the contract"):
        load_local_artifact(str(path))


def test_missing_configuration_means_no_model() -> None:
    assert load_model(Settings(app_env="dev", model_uri=None, model_path=None)) is None
