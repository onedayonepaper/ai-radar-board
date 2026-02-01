CREATE TABLE ai_keywords (
    id BIGSERIAL PRIMARY KEY,
    keyword VARCHAR(100) NOT NULL UNIQUE,
    weight INT DEFAULT 1,
    category VARCHAR(50),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT NOW()
);

CREATE INDEX idx_ai_keywords_keyword ON ai_keywords(keyword);
CREATE INDEX idx_ai_keywords_active ON ai_keywords(is_active);
