from __future__ import annotations

import pytest

from model_service.tool_contract import CONTRACT_PATH, build_contract, render


@pytest.fixture
def anyio_backend() -> str:
    return "asyncio"


@pytest.mark.anyio
async def test_contract_file_matches_server_tools() -> None:
    expected = render(await build_contract())

    assert CONTRACT_PATH.read_text(encoding="utf-8") == expected, (
        "MCP tools changed: run `uv run python -m model_service.tool_contract` and update "
        "scoring-service in the same change"
    )
