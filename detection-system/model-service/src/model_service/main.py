"""FastAPI app: MCP tools at /mcp (streamable HTTP) and GET /health for liveness checks."""

from __future__ import annotations

import logging
import os
from collections.abc import AsyncIterator
from contextlib import asynccontextmanager

from fastapi import FastAPI, Request
from mcp.server.transport_security import TransportSecuritySettings

from model_service.config import Settings
from model_service.mcp_server import build_mcp_server
from model_service.model_loader import LoadedModel, load_model
from model_service.schemas import HealthResponse

log = logging.getLogger(__name__)

_LOCAL_HOSTS = ["127.0.0.1:*", "localhost:*", "[::1]:*", "testserver"]


def _transport_security() -> TransportSecuritySettings:
    """DNS-rebinding protection for /mcp. Extra Host values (e.g. ``model-service:*`` inside
    Docker) come from MCP_ALLOWED_HOSTS, comma-separated."""
    extra = [h.strip() for h in os.environ.get("MCP_ALLOWED_HOSTS", "").split(",") if h.strip()]
    return TransportSecuritySettings(allowed_hosts=[*_LOCAL_HOSTS, *extra])


def create_app(settings: Settings | None = None, model: LoadedModel | None = None) -> FastAPI:
    """App factory. Tests pass a model directly; at runtime it is loaded from settings."""
    state: dict[str, LoadedModel | None] = {"model": model}
    mcp_server = build_mcp_server(lambda: state["model"])
    mcp_app = mcp_server.streamable_http_app(
        streamable_http_path="/mcp",
        stateless_http=True,
        json_response=True,
        transport_security=_transport_security(),
    )

    @asynccontextmanager
    async def lifespan(app: FastAPI) -> AsyncIterator[None]:
        if state["model"] is None:
            state["model"] = load_model(settings or Settings.from_env())
        loaded = state["model"]
        log.info("model-service started with model %s", loaded.version if loaded else None)
        # Mounted sub-apps don't get lifespan events, so run the MCP session manager here.
        async with mcp_server.session_manager.run():
            yield

    app = FastAPI(title="Fraud Model Service", version="1.0.0", lifespan=lifespan)

    @app.get("/health", response_model=HealthResponse)
    def health(request: Request) -> HealthResponse:
        loaded = state["model"]
        return HealthResponse(
            status="UP" if loaded else "DEGRADED",
            model_version=loaded.version if loaded else None,
        )

    # Mounted last so /health matches first; the MCP app serves exactly /mcp.
    app.mount("/", mcp_app)
    return app


app = create_app()
