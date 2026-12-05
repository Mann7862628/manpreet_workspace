"""Tool input/output models. Mirrors contracts/mcp/model-service.tools.v1.json."""

from __future__ import annotations

from enum import StrEnum
from typing import Annotated, Literal
from uuid import UUID

from pydantic import BaseModel, ConfigDict, Field


class Channel(StrEnum):
    WEB = "WEB"
    MOBILE = "MOBILE"
    POS = "POS"
    OTHER = "OTHER"


# Money is a decimal string on the wire (never a JSON number/float), max 15.4 digits.
Money = Annotated[str, Field(pattern=r"^\d{1,15}(\.\d{1,4})?$")]


class Features(BaseModel):
    """Shared feature contract. Missing values are null."""

    model_config = ConfigDict(extra="forbid")

    amount: Money
    txn_count_1h: int = Field(ge=0)
    txn_count_24h: int = Field(ge=0)
    amount_sum_24h: Money
    is_new_device: bool
    is_foreign_country: bool | None = None
    account_age_days: int | None = Field(default=None, ge=0)
    channel: Channel


class ScoreResponse(BaseModel):
    """Structured output of the score_transaction tool."""

    transaction_id: UUID
    model_score: float = Field(ge=0.0, le=1.0)
    model_version: str


class HealthResponse(BaseModel):
    status: Literal["UP", "DEGRADED"]
    model_version: str | None


class ModelInfo(BaseModel):
    status: Literal["UP", "DEGRADED"]
    model_version: str | None
    feature_names: list[str]
