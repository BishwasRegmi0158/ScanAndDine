package com.codeWithBishwash.scan_and_dine.config.ratelimit;

import com.codeWithBishwash.scan_and_dine.exception.TooManyRequestsException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
@Service
@RequiredArgsConstructor
public class RateLimiterService {

    private final StringRedisTemplate redisTemplate;
    private final RedisScript<Long> incrementAndExpireScript;

    public boolean isAllowed(String key, int limit, Duration window) {
        Long count = redisTemplate.execute(
                incrementAndExpireScript,
                Collections.singletonList(key),
                String.valueOf(window.getSeconds())
        );
        return count != null && count <= limit;
    }

    public long getRemainingTtl(String key) {
        Long ttl = redisTemplate.getExpire(key);
        return (ttl != null && ttl > 0) ? ttl : 0;
    }

    public void reset(String key) {
        redisTemplate.delete(key);
    }


    public void enforce(String key, int limit, Duration window, String errorMessage) {
        if (!isAllowed(key, limit, window)) {
            long retryAfter = getRemainingTtl(key);
            throw new TooManyRequestsException(errorMessage + " Try again in " + retryAfter + " seconds.");
        }
    }
}