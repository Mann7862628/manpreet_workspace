package com.example.fraud.scoring;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import com.example.fraud.common.event.Channel;
import com.example.fraud.scoring.config.ScoringProperties;
import com.example.fraud.scoring.domain.Features;
import com.example.fraud.scoring.domain.TransactionInput;

/** Synthetic test fixtures. No real customer data. */
public final class TestData {

    private TestData() {
    }

    public static ScoringProperties properties() {
        return new ScoringProperties(
                new ScoringProperties.Thresholds(0.50, 0.85),
                new ScoringProperties.Weights(0.4, 0.6),
                new ScoringProperties.ModelService("http://model", "/mcp", Duration.ofMillis(50), Duration.ofMillis(100),
                        Duration.ofSeconds(1)),
                new ScoringProperties.Features(Duration.ofHours(1), Duration.ofHours(24), Duration.ofDays(90)));
    }

    public static Features features(String amount, long count1h, boolean newDevice) {
        return new Features(new BigDecimal(amount), count1h, count1h, new BigDecimal("100.00"), newDevice, false,
                365, Channel.WEB);
    }

    public static TransactionInput transaction(String externalId, String amount) {
        return new TransactionInput(UUID.randomUUID(), externalId, "acct-1", "m-1", new BigDecimal(amount), "USD",
                Channel.WEB, "dev-1", "203.0.113.0", "US", Instant.parse("2026-12-01T10:00:00Z"));
    }
}
