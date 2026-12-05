package com.example.fraud.scoring.features;

import java.math.BigDecimal;
import java.time.Duration;

/** Online feature storage (Redis in production). */
public interface VelocityStore {

    /**
     * Records the transaction in the given window and returns the totals as they were before it.
     * Key format: {@code vel:{accountId}:{window}}.
     */
    WindowStats recordAndGetPrior(String accountId, String windowName, Duration window, BigDecimal amount);

    /** Remembers the device for the account; returns true if it had not been seen before. */
    boolean rememberDevice(String accountId, String deviceId, Duration memory);

    record WindowStats(long count, BigDecimal amountSum) {
        public static final WindowStats EMPTY = new WindowStats(0, BigDecimal.ZERO);
    }
}
