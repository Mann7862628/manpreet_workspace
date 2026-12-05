"""MCP tool tests: in-process client for tool behaviour, raw HTTP for the /mcp endpoint."""

from __future__ import annotations

from collections.abc import Iterator
from typing import Any

import pytest
from fastapi.testclient import TestClient
from mcp import Client

from model_service.config import Settings
from model_service.main import create_app
from model_service.mcp_server import MODEL_UNAVAILABLE, build_mcp_server
from model_service.model_loader import LoadedModel

TXN = "00000000-0000-0000-0000-000000000001"
MCP_HEADERS = {"Accept": "application/json, text/event-stream"}


@pytest.fixture
def anyio_backend() -> str:
    return "asyncio"


def features(**overrides: object) -> dict[str, object]:
    f: dict[str, object] = {
        "amount": "4500.00",
        "txn_count_1h": 3,
        "txn_count_24h": 9,
        "amount_sum_24h": "1200.50",
        "is_new_device": True,
        "is_foreign_country": None,
        "account_age_days": None,
        "channel": "WEB",
    }
    f.update(overrides)
    return f


async def call(model: LoadedModel | None, tool: str, args: dict[str, Any]) -> Any:
    async with Client(build_mcp_server(lambda: model)) as client:
        return await client.call_tool(tool, args)


@pytest.mark.anyio
async def test_lists_both_tools_with_output_schema(loaded_model: LoadedModel) -> None:
    async with Client(build_mcp_server(lambda: loaded_model)) as client:
        tools = {t.name: t for t in (await client.list_tools()).tools}

    assert set(tools) == {"score_transaction", "model_info"}
    assert tools["score_transaction"].output_schema is not None
    assert tools["score_transaction"].annotations is not None
    assert tools["score_transaction"].annotations.read_only_hint is True


@pytest.mark.anyio
async def test_score_returns_structured_probability(loaded_model: LoadedModel) -> None:
    result = await call(
        loaded_model, "score_transaction", {"transaction_id": TXN, "features": features()}
    )

    assert result.is_error is False
    body = result.structured_content
    assert body["transaction_id"] == TXN
    assert 0.0 <= body["model_score"] <= 1.0
    assert body["model_version"] == "test-model:1"


@pytest.mark.anyio
async def test_risky_transaction_scores_higher_than_safe_one(loaded_model: LoadedModel) -> None:
    risky = await call(
        loaded_model, "score_transaction", {"transaction_id": TXN, "features": features()}
    )
    safe = await call(
        loaded_model,
        "score_transaction",
        {"transaction_id": TXN, "features": features(amount="20.00", is_new_device=False)},
    )

    assert risky.structured_content["model_score"] > safe.structured_content["model_score"]


@pytest.mark.anyio
@pytest.mark.parametrize(
    "overrides",
    [
        {"amount": "-1"},
        {"amount": "1.12345"},
        {"txn_count_1h": -1},
        {"channel": "FAX"},
        {"unexpected": 1},
    ],
)
async def test_invalid_features_are_rejected(
    loaded_model: LoadedModel, overrides: dict[str, object]
) -> None:
    result = await call(
        loaded_model,
        "score_transaction",
        {"transaction_id": TXN, "features": features(**overrides)},
    )

    assert result.is_error is True


@pytest.mark.anyio
async def test_score_fails_with_model_unavailable_so_caller_falls_back() -> None:
    result = await call(None, "score_transaction", {"transaction_id": TXN, "features": features()})

    assert result.is_error is True
    assert MODEL_UNAVAILABLE in result.content[0].text


@pytest.mark.anyio
async def test_model_info(loaded_model: LoadedModel) -> None:
    up = await call(loaded_model, "model_info", {})
    down = await call(None, "model_info", {})

    assert up.structured_content["status"] == "UP"
    assert up.structured_content["model_version"] == "test-model:1"
    assert "amount" in up.structured_content["feature_names"]
    assert down.structured_content == {
        "status": "DEGRADED",
        "model_version": None,
        "feature_names": [],
    }


def test_mcp_endpoint_answers_stateless_json_rpc_over_http(client: TestClient) -> None:
    resp = client.post(
        "/mcp",
        headers=MCP_HEADERS,
        json={
            "jsonrpc": "2.0",
            "id": 1,
            "method": "initialize",
            "params": {
                "protocolVersion": "2025-06-18",
                "capabilities": {},
                "clientInfo": {"name": "test", "version": "1"},
            },
        },
    )

    assert resp.status_code == 200
    assert resp.headers["content-type"].startswith("application/json")
    assert resp.json()["result"]["serverInfo"]["name"] == "fraud-model-service"


def test_mcp_rejects_unknown_host(client: TestClient) -> None:
    resp = client.post(
        "/mcp",
        headers={**MCP_HEADERS, "Host": "evil.example"},
        json={"jsonrpc": "2.0", "id": 1, "method": "ping"},
    )

    assert resp.status_code in (400, 421)


def test_health_reports_loaded_model(client: TestClient) -> None:
    assert client.get("/health").json() == {"status": "UP", "model_version": "test-model:1"}


@pytest.fixture
def no_model_client() -> Iterator[TestClient]:
    with TestClient(
        create_app(settings=Settings(app_env="dev", model_uri=None, model_path=None))
    ) as c:
        yield c


def test_health_degraded_without_model(no_model_client: TestClient) -> None:
    assert no_model_client.get("/health").json() == {"status": "DEGRADED", "model_version": None}
