CREATE TABLE cases (
    id             BIGSERIAL PRIMARY KEY,
    transaction_id VARCHAR(64) NOT NULL UNIQUE  REFERENCES transactions (transaction_id),
    status         VARCHAR(20) NOT NULL,
    risk_score     DOUBLE PRECISION NOT NULL,
    model_version  VARCHAR(50) NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL
);