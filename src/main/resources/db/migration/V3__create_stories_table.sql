CREATE TABLE stories (
    hn_id BIGINT PRIMARY KEY,
    type VARCHAR(20) NOT NULL DEFAULT 'story',
    title TEXT NOT NULL,
    url TEXT,
    by_user VARCHAR(100),
    hn_time TIMESTAMP,
    score INT DEFAULT 0,
    descendants INT DEFAULT 0,
    raw_json JSONB,
    last_fetched_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE INDEX idx_stories_hn_time ON stories(hn_time DESC);
CREATE INDEX idx_stories_score ON stories(score DESC);
CREATE INDEX idx_stories_type ON stories(type);
CREATE INDEX idx_stories_last_fetched ON stories(last_fetched_at);
