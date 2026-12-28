CREATE TABLE case_reports (
    id             BIGSERIAL PRIMARY KEY,
    case_id        BIGINT NOT NULL UNIQUE REFERENCES cases (id),
    status         VARCHAR(20) NOT NULL,
    summary        TEXT,
    risk           VARCHAR(10),
    sources        TEXT[] NOT NULL,
    model          VARCHAR(100) NOT NULL,
    prompt_version VARCHAR(20) NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL,
    CHECK (status = 'NEEDS_HUMAN' OR (summary IS NOT NULL AND risk IS NOT NULL))
);
