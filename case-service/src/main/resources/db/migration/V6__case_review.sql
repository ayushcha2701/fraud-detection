-- two people cannot decide the same case at the same time
ALTER TABLE cases ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

CREATE TABLE case_audit (
    id             BIGSERIAL PRIMARY KEY,
    case_id        BIGINT NOT NULL REFERENCES cases (id),
    actor_id       VARCHAR(100) NOT NULL,
    actor_name     VARCHAR(255) NOT NULL,
    status_before  VARCHAR(20) NOT NULL,
    status_after   VARCHAR(20) NOT NULL,
    reason         VARCHAR(1000) NOT NULL,
    model_version  VARCHAR(50) NOT NULL,
    agent_model    VARCHAR(100),
    prompt_version VARCHAR(20),
    created_at     TIMESTAMPTZ NOT NULL
);

CREATE INDEX case_audit_case_id ON case_audit (case_id);

-- the log can only grow: no changes, no deletes
CREATE FUNCTION case_audit_is_append_only() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'case_audit is append-only';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER case_audit_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON case_audit
    FOR EACH STATEMENT EXECUTE FUNCTION case_audit_is_append_only();
