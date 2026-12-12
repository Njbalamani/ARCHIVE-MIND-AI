package com.archivemind.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cache for AI embeddings. Uses Redis when reachable (docker profile) and
 * transparently falls back to an in-process TTL map so local development
 * works without Redis running. Cache failures never break a request.
 */
@Service
public class SemanticCacheService {

    private static final Logger log = LoggerFactory.getLogger(SemanticCacheService.class);
    private static final Duration TTL = Duration.ofHours(6);

    private final StringRedisTemplate redis;
    private final Map<String, Entry> memory = new ConcurrentHashMap<>();
    private volatile boolean redisWarned = false;

    public SemanticCacheService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    private record Entry(String value, Instant expiresAt) {}

    public String get(String key) {
        try {
            String value = redis.opsForValue().get("archivemind:" + key);
            if (value != null) return value;
        } catch (Exception e) {
            warnOnce(e);
        }
        Entry entry = memory.get(key);
        if (entry != null && entry.expiresAt().isAfter(Instant.now())) {
            return entry.value();
        }
        memory.remove(key);
        return null;
    }

    public void put(String key, String value) {
        try {
            redis.opsForValue().set("archivemind:" + key, value, TTL);
        } catch (Exception e) {
            warnOnce(e);
        }
        memory.put(key, new Entry(value, Instant.now().plus(TTL)));
    }

    public String backend() {
        try {
            redis.getConnectionFactory().getConnection().ping();
            return "redis";
        } catch (Exception e) {
            return "in-memory";
        }
    }

    private void warnOnce(Exception e) {
        if (!redisWarned) {
            redisWarned = true;
            log.info("Redis unavailable, semantic cache using in-memory fallback: {}", e.getMessage());
        }
    }
}
