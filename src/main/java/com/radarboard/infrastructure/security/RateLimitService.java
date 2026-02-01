package com.radarboard.infrastructure.security;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class RateLimitService {

    private final StringRedisTemplate redisTemplate;

    private static final String RATE_LIMIT_SCRIPT = """
            local current = redis.call('INCR', KEYS[1])
            if current == 1 then
                redis.call('EXPIRE', KEYS[1], ARGV[1])
            end
            if current > tonumber(ARGV[2]) then
                return 0
            end
            return 1
            """;

    private final DefaultRedisScript<Long> rateLimitScript = new DefaultRedisScript<>(RATE_LIMIT_SCRIPT, Long.class);

    public boolean isAllowed(String key, int maxRequests, int windowSeconds) {
        Long result = redisTemplate.execute(
                rateLimitScript,
                Collections.singletonList(key),
                String.valueOf(windowSeconds),
                String.valueOf(maxRequests)
        );
        return result != null && result == 1L;
    }

    public boolean isLoginAllowed(String ipAddress) {
        String key = "rate:login:" + ipAddress;
        return isAllowed(key, 10, 60);
    }

    public boolean isBookmarkAllowed(Long userId) {
        String key = "rate:bookmark:" + userId;
        return isAllowed(key, 30, 60);
    }

    public long getRemainingRequests(String key, int maxRequests) {
        String countStr = redisTemplate.opsForValue().get(key);
        if (countStr == null) {
            return maxRequests;
        }
        long count = Long.parseLong(countStr);
        return Math.max(0, maxRequests - count);
    }

    public long getRetryAfterSeconds(String key) {
        Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        return ttl != null && ttl > 0 ? ttl : 0;
    }
}
