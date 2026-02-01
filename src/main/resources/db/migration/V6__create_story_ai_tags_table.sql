CREATE TABLE story_ai_tags (
    id BIGSERIAL PRIMARY KEY,
    hn_id BIGINT NOT NULL REFERENCES stories(hn_id) ON DELETE CASCADE,
    is_ai BOOLEAN NOT NULL DEFAULT FALSE,
    match_score INT DEFAULT 0,
    matched_keywords TEXT[],
    analyzed_at TIMESTAMP DEFAULT NOW(),
    UNIQUE(hn_id)
);

CREATE INDEX idx_story_ai_tags_hn_id ON story_ai_tags(hn_id);
CREATE INDEX idx_story_ai_tags_is_ai ON story_ai_tags(is_ai);
CREATE INDEX idx_story_ai_tags_score ON story_ai_tags(match_score DESC);
