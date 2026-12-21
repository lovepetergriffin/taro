CREATE TABLE IF NOT EXISTS readings (
    id VARCHAR(32) PRIMARY KEY,
    owner_id VARCHAR(64) NOT NULL,
    created BIGINT NOT NULL,
    expires BIGINT NOT NULL,
    saved BOOLEAN NOT NULL,
    request_body TEXT NOT NULL,
    snapshot TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS reading_owner ON readings(owner_id, created);
CREATE INDEX IF NOT EXISTS reading_expiry ON readings(expires);

CREATE TABLE IF NOT EXISTS turns (
    id VARCHAR(32) PRIMARY KEY,
    reading_id VARCHAR(32) NOT NULL REFERENCES readings(id) ON DELETE CASCADE,
    seq INTEGER NOT NULL,
    question VARCHAR(300) NOT NULL,
    state VARCHAR(16) NOT NULL,
    channel VARCHAR(16) NOT NULL,
    created BIGINT NOT NULL,
    deadline BIGINT NOT NULL,
    answer TEXT,
    UNIQUE(reading_id, seq)
);
-- Upgrade existing databases without changing saved readings or answers.
DROP INDEX IF EXISTS job_queue;
ALTER TABLE turns DROP COLUMN IF EXISTS node_id;
ALTER TABLE turns DROP COLUMN IF EXISTS attempts;

CREATE TABLE IF NOT EXISTS daily_usage (
    client_id VARCHAR(64) NOT NULL,
    usage_day DATE NOT NULL,
    used INTEGER NOT NULL,
    PRIMARY KEY (client_id, usage_day)
);
