CREATE TABLE story_snapshots (
    id BIGSERIAL PRIMARY KEY,
    hn_id BIGINT NOT NULL REFERENCES stories(hn_id) ON DELETE CASCADE,
    bucket_ts TIMESTAMP NOT NULL,
    score INT NOT NULL DEFAULT 0,
    descendants INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT NOW(),
    UNIQUE(hn_id, bucket_ts)
);

CREATE INDEX idx_story_snapshots_hn_id ON story_snapshots(hn_id);
CREATE INDEX idx_story_snapshots_bucket_ts ON story_snapshots(bucket_ts DESC);
CREATE INDEX idx_story_snapshots_hn_id_bucket ON story_snapshots(hn_id, bucket_ts DESC);
