CREATE TABLE cases (
    id              UUID PRIMARY KEY,
    assessment_id   UUID             NOT NULL UNIQUE,
    transaction_id  UUID             NOT NULL,
    account_id      VARCHAR(100)     NOT NULL,
    decision        VARCHAR(10)      NOT NULL CHECK (decision IN ('APPROVE', 'REVIEW', 'DECLINE')),
    final_score     DOUBLE PRECISION NOT NULL,
    reasons         JSONB            NOT NULL,
    status          VARCHAR(12)      NOT NULL CHECK (status IN ('OPEN', 'IN_REVIEW', 'CLOSED')),
    assignee        VARCHAR(100),
    resolution      VARCHAR(10)      CHECK (resolution IN ('FRAUD', 'LEGIT', 'UNKNOWN')),
    notes           VARCHAR(2000),
    created_at      TIMESTAMPTZ      NOT NULL,
    updated_at      TIMESTAMPTZ      NOT NULL,
    version         BIGINT           NOT NULL DEFAULT 0
);
CREATE INDEX idx_cases_status_created ON cases (status, created_at);
CREATE INDEX idx_cases_transaction ON cases (transaction_id);

CREATE TABLE labels (
    id              UUID PRIMARY KEY,
    transaction_id  UUID        NOT NULL,
    case_id         UUID        REFERENCES cases (id),
    label           VARCHAR(10) NOT NULL CHECK (label IN ('FRAUD', 'LEGIT')),
    source          VARCHAR(12) NOT NULL CHECK (source IN ('ANALYST', 'CHARGEBACK', 'CUSTOMER')),
    labelled_at     TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_labels_transaction ON labels (transaction_id);
