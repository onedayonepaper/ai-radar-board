INSERT INTO ai_keywords (keyword, weight, category) VALUES
-- LLM Models
('llm', 3, 'model'),
('gpt', 3, 'model'),
('claude', 3, 'model'),
('gemini', 3, 'model'),
('chatgpt', 3, 'model'),
('openai', 3, 'company'),
('anthropic', 3, 'company'),
('mistral', 3, 'model'),
('llama', 3, 'model'),
('deepseek', 3, 'model'),
('qwen', 2, 'model'),
('phi', 2, 'model'),

-- AI Concepts
('agent', 2, 'concept'),
('rag', 2, 'concept'),
('vector', 2, 'concept'),
('embedding', 2, 'concept'),
('transformer', 2, 'concept'),
('attention', 2, 'concept'),
('inference', 2, 'concept'),
('fine-tuning', 2, 'concept'),
('finetuning', 2, 'concept'),
('quantization', 2, 'concept'),
('lora', 2, 'concept'),
('qlora', 2, 'concept'),
('moe', 2, 'concept'),
('mixture-of-experts', 2, 'concept'),
('context-window', 2, 'concept'),
('tokenizer', 2, 'concept'),

-- Alignment & Safety
('alignment', 2, 'safety'),
('rlhf', 2, 'safety'),
('dpo', 2, 'safety'),
('constitutional-ai', 2, 'safety'),

-- Image AI
('diffusion', 2, 'image'),
('stable-diffusion', 2, 'image'),
('midjourney', 2, 'image'),
('dall-e', 2, 'image'),
('dalle', 2, 'image'),
('imagen', 2, 'image'),

-- Tools & Frameworks
('vllm', 2, 'tool'),
('ollama', 2, 'tool'),
('langchain', 2, 'tool'),
('huggingface', 2, 'tool'),
('pytorch', 1, 'framework'),
('tensorflow', 1, 'framework'),
('jax', 1, 'framework'),

-- Hardware
('gpu', 1, 'hardware'),
('cuda', 1, 'hardware'),
('tensor', 1, 'hardware'),

-- General AI Terms
('ai', 1, 'general'),
('artificial-intelligence', 2, 'general'),
('machine-learning', 2, 'general'),
('deep-learning', 2, 'general'),
('neural-network', 2, 'general'),
('neural-net', 2, 'general'),

-- Evaluation
('eval', 1, 'evaluation'),
('benchmark', 1, 'evaluation'),
('leaderboard', 1, 'evaluation')
ON CONFLICT (keyword) DO NOTHING;
