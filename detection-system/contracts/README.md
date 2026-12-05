# Contracts

Single source of truth for APIs and events. Change the contract first, then update the Java and Python sides in the same PR.

| File | Producer | Consumers |
|---|---|---|
| `openapi/scoring-api.v1.yaml` | scoring-service | upstream payment/order systems |
| `mcp/model-service.tools.v1.json` | model-service (MCP tools `score_transaction`, `model_info` at `POST /mcp`) | scoring-service; `ml/` trains on its feature list |
| `openapi/model-service.v1.yaml` | model-service (`GET /health` only) | health checks |
| `events/transaction.v1.schema.json` | ingestion-service (`transactions.raw` → `transactions.enriched`) | scoring-service |
| `events/risk-decision.v1.schema.json` | scoring-service (`risk.decisions`) | case-service |
| `events/case-label.v1.schema.json` | case-service (`cases.labels`) | ml/ (training data) |

The MCP contract is generated from the server: `cd model-service && uv run python -m model_service.tool_contract`. A model-service test fails if the file and the server's tools differ.

Versioning: never change a published schema in place. Add `*.v2.*` and run both until all consumers have moved.
