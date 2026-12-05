# CLAUDE.md — Fraud Detection System

> Legend: **TODO** = not decided yet. **Default (confirm)** = a proposed choice the owner still has to confirm.
> This is the only CLAUDE.md for the project. Don't add CLAUDE.md files in subfolders; put new guidance here.

## 1. Project overview

A fraud detection system that scores transactions in near real time and flags suspicious ones for review.

- **Input:** transaction events (payments/orders) from upstream systems. TODO: name the source systems and confirm whether they include the e-commerce platform.
- **Output:** a risk score (0.0–1.0), a decision (`APPROVE` / `REVIEW` / `DECLINE`), and the reasons behind it.
- **How it decides:** a deterministic rules engine (Java) combined with an ML model score (Python). The final decision = rules + model score checked against configurable thresholds.
- **Users:** upstream services (synchronous scoring API), fraud analysts (case review), data scientists (model training).
- Latency target: TODO. Default (confirm): p99 < 150 ms for synchronous scoring.
- Deployment target: TODO (Docker Compose locally; production platform undecided).

## 2. Tech stack

| Area | Choice | Status |
|---|---|---|
| Java services | Java 21, Spring Boot 4.x, Maven multi-module | Decided |
| ML / model service | Python 3.12, FastAPI, scikit-learn + XGBoost/LightGBM | Default (confirm) |
| Python tooling | `uv` for deps, `ruff` lint/format, `mypy`, `pytest` | Default (confirm) |
| Messaging | Apache Kafka for transaction and decision events | Default (confirm) |
| Transactional DB | PostgreSQL (cases, rules, decisions) | Default (confirm) |
| Feature store / cache | Redis for online features (velocity counters, etc.) | Default (confirm) |
| Model tracking | MLflow (experiments, model registry) | Default (confirm) |
| Java ↔ Python | MCP (Model Context Protocol) over streamable HTTP: scoring-service calls model-service's `score_transaction` tool at `POST /mcp` (stateless, JSON responses). Java MCP SDK 2.2 client, Python `mcp` 2.x server | Decided |
| Java testing | JUnit 5, Mockito, Testcontainers | Default (confirm) |
| Local infra | Docker Compose | Default (confirm) |
| CI | TODO (e.g. GitHub Actions) | TODO |

## 3. Repository layout

```
detection-system/
├── CLAUDE.md                  # this file (the only one)
├── pom.xml                    # Maven parent POM (Java modules only)
├── common/                    # shared Java DTOs, events, utilities
├── ingestion-service/         # Java: consumes transactions, enriches, publishes to Kafka
├── scoring-service/           # Java: public scoring API, rules engine, calls model-service, decides
├── case-service/              # Java: review cases, analyst decisions, feedback labels
├── model-service/             # Python: MCP server (FastAPI) for model inference; tools at /mcp, GET /health
│   ├── pyproject.toml
│   ├── src/model_service/
│   └── tests/
├── ml/                        # Python: training pipelines, features, notebooks
│   ├── pyproject.toml
│   ├── src/fraud_ml/
│   ├── notebooks/             # exploration only; no production logic
│   └── tests/
├── contracts/                 # OpenAPI specs + event schemas shared by Java and Python
├── deploy/                    # docker-compose.yml, env templates
└── docs/                      # ADRs, architecture notes
```

TODO: confirm the service split. `case-service` could be merged into `scoring-service` for a first version.

## 4. Commands

All commands run from `detection-system/` unless stated otherwise. `mvnw verify` also runs the `*IT` tests, which need Docker running.

**Local infrastructure**
```bash
docker compose -f deploy/docker-compose.yml up -d      # Kafka, Postgres, Redis, MLflow
docker compose -f deploy/docker-compose.yml down
```

**Java (Maven)**
```bash
./mvnw clean verify                                    # build + all tests
./mvnw -pl scoring-service -am spring-boot:run         # run one service
./mvnw -pl scoring-service test                        # tests for one module
./mvnw -pl scoring-service test -Dtest=RuleEngineTest  # single test class
```

**Python (uv)**
```bash
cd model-service && uv sync                            # install deps
cd model-service && uv run uvicorn model_service.main:app --reload --port 8090
cd model-service && uv run pytest                      # tests
cd ml && uv run python -m fraud_ml.train --config configs/train.yaml   # train a model
uv run ruff check . && uv run ruff format --check . && uv run mypy src
```

**Ports (default, confirm):** ingestion 8081, scoring 8082, case 8083, model-service 8090 (MCP endpoint `http://localhost:8090/mcp`).

**MCP contract and live check**
```bash
cd model-service && uv run python -m model_service.tool_contract   # regenerate contracts/mcp/model-service.tools.v1.json
MODEL_SERVICE_URL=http://localhost:8090 ./mvnw -pl scoring-service verify -Dit.test=ModelServiceMcpIT   # Java client vs running model-service
```

## 5. Data model

Core entities (PostgreSQL unless noted). Field lists are a starting point. TODO: finalise them.

- **Transaction**: `id` (UUID), `external_id`, `account_id`, `merchant_id`, `amount` (DECIMAL(19,4)), `currency` (ISO 4217), `channel`, `device_id`, `ip_address`, `country`, `occurred_at` (UTC), `received_at`.
- **Account**: `id`, `created_at`, `country`, `risk_tier`. Only the fields scoring needs; the owning system stays the source of truth.
- **RiskAssessment**: `id`, `transaction_id`, `rule_score`, `model_score`, `final_score`, `decision` (`APPROVE|REVIEW|DECLINE`), `model_version`, `ruleset_version`, `reasons` (JSONB list of reason codes), `latency_ms`, `created_at`.
- **Rule**: `id`, `code`, `description`, `expression`, `weight`, `action`, `enabled`, `version`, `updated_by`, `updated_at`.
- **Case**: `id`, `assessment_id`, `status` (`OPEN|IN_REVIEW|CLOSED`), `assignee`, `resolution` (`FRAUD|LEGIT|UNKNOWN`), `notes`, timestamps.
- **Label**: `transaction_id`, `label` (`FRAUD|LEGIT`), `source` (`ANALYST|CHARGEBACK|CUSTOMER`), `labelled_at`. This is what training uses.
- **Online features (Redis)**: velocity counters keyed like `vel:{account_id}:{window}` (e.g. transaction count and amount over 1h/24h), with a TTL.

**Events (Kafka topics, default names):** `transactions.raw`, `transactions.enriched`, `risk.decisions`, `cases.labels`. Schemas live in `contracts/` and are versioned. Breaking changes need a new version.

Rules:
- Money is always `BigDecimal` (Java) or `Decimal` (Python), never float.
- All timestamps are UTC, ISO-8601.
- Every `RiskAssessment` records `model_version` and `ruleset_version` so any decision can be reproduced.

## 6. Code style and conventions

**General**
- Keep the contract in `contracts/` as the single source of truth for APIs and events. Update it first, then the Java and Python code.
- Reason codes are stable `UPPER_SNAKE_CASE` constants (e.g. `HIGH_VELOCITY_1H`, `NEW_DEVICE_HIGH_AMOUNT`).
- Thresholds, weights and feature windows go in configuration, not hard-coded.

**Java**
- Package root: `com.example.fraud.<service>` (`common`, `ingestion`, `scoring`, `cases`). TODO: `com.example` is a placeholder; pick the real group id.
- Layering: `api` (controllers, DTOs) → `service` → `domain` → `repository`. Controllers hold no business logic.
- Use constructor injection only; prefer records for DTOs and events.
- Bean Validation on all inbound DTOs; one global `@RestControllerAdvice` per service for errors (RFC 9457 problem details).
- Tests: `*Test` for unit tests, `*IT` for integration tests with Testcontainers.

**Python**
- Typed code everywhere; `mypy` must pass. Pydantic models for request/response schemas.
- `ruff` handles both linting and formatting (line length 100, default, confirm).
- Notebooks are for exploration only. Move any logic that matters into `src/` with tests.
- Training must be reproducible: fixed random seeds, a config file per run, data snapshot ID and metrics logged to MLflow.
- Model artifacts are loaded from the MLflow registry by version, never from a local path in production.

## 7. Workflow

- **Branches:** `main` is always releasable. Work on `feat/<short-desc>`, `fix/<short-desc>`, `chore/<short-desc>`, `ml/<short-desc>` (model experiments). Never commit directly to `main`.
- **Commits:** Conventional Commits with the module as scope, e.g.
  `feat(scoring-service): add velocity rule`, `fix(model-service): handle missing device_id`, `chore(ml): bump xgboost`.
  Use `!` or a `BREAKING CHANGE:` footer for contract changes.
- **PRs:** one logical change per PR. The description says what changed, why, and how it was tested. CI (build, tests, lint) must be green. TODO: required reviewers and branch protection.
- **Model changes:** a PR that changes the production model must include evaluation metrics against the current model (precision/recall at the decision threshold, PR-AUC) and the MLflow run ID.

## 8. Do not

- Don't log or store full card numbers (PAN), CVV, or other raw payment credentials. Mask or tokenise them before they enter the system.
- Don't log personal data (names, emails, full IP addresses) at INFO level or above.
- Don't commit secrets, `.env` files, real customer data or production data extracts. Use synthetic data for tests and fixtures.
- Don't hard-code thresholds, rule weights or model paths.
- Don't change a published event or API schema in place. Add a new version.
- Don't let a model-service outage block payments silently. The scoring service must fall back to rules-only and record that it did.
- Don't put training logic in `model-service`, or inference-serving logic in `ml/`.
- Don't use floating point for money.
- Don't add CLAUDE.md files in subfolders.

## 9. Notes for Claude

- This project lives at `D:\Workspace\claude-demo-project\detection-system`, next to the e-commerce platform in `../Ecommerce`. They are separate projects: don't edit `../Ecommerce` from here.
- Read the relevant contract in `contracts/` before you change an endpoint or event, and update both the Java and Python sides in the same change.
- For Java changes, run `./mvnw -pl <module> -am verify`. For Python changes, run `ruff`, `mypy` and `pytest` in the affected project. Report actual results.
- Items marked TODO or Default (confirm) are not settled. Ask before building on them, and don't silently promote a default to a decision.
- Fraud decisions affect real customers. When you change scoring logic, explain the effect on decisions, and add tests that cover the edge cases (thresholds, missing features, model fallback).
- Rules are rows in the `rules` table (scoring DB, seeded by Flyway `V2__seed_starter_rules.sql`). `expression` is a read-only SpEL boolean over: `amount`, `txnCount1h`, `txnCount24h`, `amountSum24h`, `newDevice`, `foreignCountry`, `accountAgeDays`, `channel`. `action` is `SCORE`, `REVIEW` (at least review) or `DECLINE` (forces decline).
- model-service is an MCP server, not a REST API. Tools: `score_transaction(transaction_id, features)` and `model_info()`. Contract: `contracts/mcp/model-service.tools.v1.json`, generated from the server; a test fails if they drift. When you change a tool, regenerate the contract and update `scoring-service/.../client/ModelClient.java` in the same change. Money fields are decimal strings. Extra allowed Host headers for `/mcp` (e.g. `model-service:*` in Docker) go in `MCP_ALLOWED_HOSTS`.
- scoring-service keeps one initialised MCP client (handshake at startup, `init-timeout` 1s) and bounds each call with `request-timeout` 100ms; on any failure it drops the client, reconnects on the next call, and scores rules-only.
- Decision: `finalScore = 0.4*ruleScore + 0.6*modelScore`, or rules-only with reason `MODEL_UNAVAILABLE` when model-service fails. Then thresholds (review 0.50, decline 0.85, inclusive). All values are Default (confirm) and live under `fraud.scoring` in `scoring-service/src/main/resources/application.yml`.
- TODO: the case-service analyst API has no authentication yet. TODO: decide how `accounts` get synced into the scoring DB.
- Training uses synthetic data (`ml/src/fraud_ml/synthetic.py`) until labelled data from `cases.labels` is wired in (TODO).
- Keep this file current: when a TODO gets decided, update it here.
