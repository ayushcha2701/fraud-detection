-- when Kafka confirmed that the agent was told about the case; null means "not told yet"
ALTER TABLE cases ADD COLUMN announced_at TIMESTAMPTZ;

-- cases from before this column are treated as told, so they are not all sent again
UPDATE cases SET announced_at = created_at;

CREATE INDEX cases_not_announced ON cases (id) WHERE announced_at IS NULL;
CREATE INDEX transactions_not_scored ON transactions (id) WHERE score_status = 'PENDING_SCORE';
