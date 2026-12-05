package com.example.fraud.scoring.features;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

/**
 * Tumbling-window counters in Redis hashes. Amounts are stored as integer minor units (scale 4)
 * so money is never held as floating point.
 */
@Component
public class RedisVelocityStore implements VelocityStore {

    private static final int SCALE = 4;

    /** Atomically read prior totals, increment, and start the window TTL on first use. */
    @SuppressWarnings("rawtypes")
    private static final RedisScript<List> RECORD = RedisScript.of("""
            local prior = redis.call('HMGET', KEYS[1], 'count', 'amount_minor')
            redis.call('HINCRBY', KEYS[1], 'count', 1)
            redis.call('HINCRBY', KEYS[1], 'amount_minor', ARGV[1])
            if redis.call('TTL', KEYS[1]) < 0 then redis.call('EXPIRE', KEYS[1], ARGV[2]) end
            return prior
            """, List.class);

    private final StringRedisTemplate redis;

    public RedisVelocityStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public WindowStats recordAndGetPrior(String accountId, String windowName, Duration window, BigDecimal amount) {
        String key = "vel:" + accountId + ":" + windowName;
        long minor = amount.setScale(SCALE, RoundingMode.HALF_UP).unscaledValue().longValueExact();
        List<?> prior = redis.execute(RECORD, List.of(key), Long.toString(minor), Long.toString(window.toSeconds()));
        if (prior == null || prior.size() < 2 || prior.get(0) == null) {
            return WindowStats.EMPTY;
        }
        long count = Long.parseLong(prior.get(0).toString());
        long sumMinor = prior.get(1) == null ? 0 : Long.parseLong(prior.get(1).toString());
        return new WindowStats(count, BigDecimal.valueOf(sumMinor, SCALE));
    }

    @Override
    public boolean rememberDevice(String accountId, String deviceId, Duration memory) {
        String key = "dev:" + accountId;
        Long added = redis.opsForSet().add(key, deviceId);
        redis.expire(key, memory);
        return added != null && added > 0;
    }
}
