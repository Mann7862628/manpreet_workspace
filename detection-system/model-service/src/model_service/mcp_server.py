"""MCP server exposing the fraud model as tools (contracts/mcp/model-service.tools.v1.json).

scoring-service calls ``score_transaction`` over MCP streamable HTTP at ``/mcp``. The server runs
stateless with plain JSON responses: no session state to lose, one HTTP round trip per call.
"""

from __future__ import annotations

from collections.abc import Callable
from uuid import UUID

from mcp.server.mcpserver import MCPServer
from mcp.server.mcpserver.exceptions import ToolError
from mcp.types import ToolAnnotations

from model_service.features import to_frame
from model_service.model_loader import LoadedModel
from model_service.schemas import Features, ModelInfo, ScoreResponse

MODEL_UNAVAILABLE = "MODEL_UNAVAILABLE"

_READ_ONLY = ToolAnnotations(readOnlyHint=True, idempotentHint=True, openWorldHint=False)


def build_mcp_server(get_model: Callable[[], LoadedModel | None]) -> MCPServer:
    """Create the MCP server. ``get_model`` returns the currently loaded model (or None)."""
    server = MCPServer(
        name="fraud-model-service",
        version="1.0.0",
        instructions=(
            "Scores pre-computed fraud feature vectors. Feature computation happens in "
            "scoring-service; this server only runs the model."
        ),
    )

    @server.tool(
        name="score_transaction",
        title="Score a transaction",
        description=(
            "Return the fraud model's probability (0-1) for one transaction's feature vector. "
            "Fails with MODEL_UNAVAILABLE when no model is loaded; callers then fall back to "
            "rules-only."
        ),
        annotations=_READ_ONLY,
    )
    def score_transaction(transaction_id: UUID, features: Features) -> ScoreResponse:
        loaded = get_model()
        if loaded is None:
            raise ToolError(f"{MODEL_UNAVAILABLE}: no model loaded")
        frame = to_frame(features, loaded.feature_names)
        proba = float(loaded.predictor.predict_proba(frame)[0][1])
        return ScoreResponse(
            transaction_id=transaction_id,
            model_score=min(1.0, max(0.0, proba)),
            model_version=loaded.version,
        )

    @server.tool(
        name="model_info",
        title="Loaded model",
        description="Return the loaded model version and the features it expects.",
        annotations=_READ_ONLY,
    )
    def model_info() -> ModelInfo:
        loaded = get_model()
        if loaded is None:
            return ModelInfo(status="DEGRADED", model_version=None, feature_names=[])
        return ModelInfo(
            status="UP", model_version=loaded.version, feature_names=list(loaded.feature_names)
        )

    return server
