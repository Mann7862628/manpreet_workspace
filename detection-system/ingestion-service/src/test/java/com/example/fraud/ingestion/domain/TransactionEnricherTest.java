package com.example.fraud.ingestion.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.example.fraud.common.event.Channel;
import com.example.fraud.common.event.TransactionEvent;

class TransactionEnricherTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:05Z");
    private final TransactionEnricher enricher = new TransactionEnricher(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void shouldNormaliseCodesMaskIpAndStampReceivedAt() {
        var raw = new TransactionEvent(1, UUID.randomUUID(), "ext-1", "acct-1", "m-1", new BigDecimal("25.50"),
                "usd", Channel.WEB, "dev-1", "198.51.100.77", "gb", Instant.parse("2026-12-01T10:00:00Z"), null);

        var enriched = enricher.enrich(raw);

        assertThat(enriched.currency()).isEqualTo("USD");
        assertThat(enriched.country()).isEqualTo("GB");
        assertThat(enriched.ipAddress()).isEqualTo("198.51.100.0");
        assertThat(enriched.receivedAt()).isEqualTo(NOW);
        assertThat(enriched.amount()).isEqualByComparingTo("25.50");
        assertThat(enriched.transactionId()).isEqualTo(raw.transactionId());
    }

    @Test
    void shouldKeepMissingOptionalFieldsNull() {
        var raw = new TransactionEvent(1, UUID.randomUUID(), "ext-2", "acct-2", null, BigDecimal.ONE,
                "EUR", Channel.POS, null, null, " ", Instant.parse("2026-12-01T10:00:00Z"), null);

        var enriched = enricher.enrich(raw);

        assertThat(enriched.country()).isNull();
        assertThat(enriched.ipAddress()).isNull();
    }
}
