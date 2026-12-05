CREATE TABLE accounts (
    id          VARCHAR(100) PRIMARY KEY,
    created_at  TIMESTAMPTZ  NOT NULL,
    country     CHAR(2),
    risk_tier   VARCHAR(20)
);

CREATE TABLE transactions (
    id           UUID PRIMARY KEY,
    external_id  VARCHAR(100)   NOT NULL UNIQUE,
    account_id   VARCHAR(100)   NOT NULL,
    merchant_id  VARCHAR(100),
    amount       DECIMAL(19, 4) NOT NULL CHECK (amount >= 0),
    currency     CHAR(3)        NOT NULL,
    channel      VARCHAR(10)    NOT NULL,
    device_id    VARCHAR(200),
    ip_address   VARCHAR(45),   -- masked value only
    country      CHAR(2),
    occurred_at  TIMESTAMPTZ    NOT NULL,
    received_at  TIMESTAMPTZ    NOT NULL
);
CREATE INDEX idx_transactions_account_occurred ON transactions (account_id, occurred_at);

CREATE TABLE risk_assessments (
    id               UUID PRIMARY KEY,
    transaction_id   UUID             NOT NULL REFERENCES transactions (id),
    external_id      VARCHAR(100)     NOT NULL UNIQUE,
    rule_score       DOUBLE PRECISION NOT NULL CHECK (rule_score BETWEEN 0 AND 1),
    model_score      DOUBLE PRECISION CHECK (model_score BETWEEN 0 AND 1),
    final_score      DOUBLE PRECISION NOT NULL CHECK (final_score BETWEEN 0 AND 1),
    decision         VARCHAR(10)      NOT NULL CHECK (decision IN ('APPROVE', 'REVIEW', 'DECLINE')),
    model_version    VARCHAR(100)     NOT NULL,
    ruleset_version  VARCHAR(100)     NOT NULL,
    model_fallback   BOOLEAN          NOT NULL,
    reasons          JSONB            NOT NULL,
    latency_ms       BIGINT           NOT NULL,
    created_at       TIMESTAMPTZ      NOT NULL
);
CREATE INDEX idx_risk_assessments_transaction ON risk_assessments (transaction_id);
CREATE INDEX idx_risk_assessments_decision_created ON risk_assessments (decision, created_at);

CREATE TABLE rules (
    id           BIGSERIAL PRIMARY KEY,
    code         VARCHAR(100)     NOT NULL UNIQUE,
    description  VARCHAR(500)     NOT NULL,
    expression   VARCHAR(1000)    NOT NULL,
    weight       DOUBLE PRECISION NOT NULL CHECK (weight BETWEEN 0 AND 1),
    action       VARCHAR(10)      NOT NULL CHECK (action IN ('SCORE', 'REVIEW', 'DECLINE')),
    enabled      BOOLEAN          NOT NULL DEFAULT TRUE,
    version      INT              NOT NULL DEFAULT 1,
    updated_by   VARCHAR(100)     NOT NULL,
    updated_at   TIMESTAMPTZ      NOT NULL DEFAULT now()
);
