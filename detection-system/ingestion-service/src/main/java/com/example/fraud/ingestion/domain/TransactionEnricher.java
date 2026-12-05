package com.example.fraud.ingestion.domain;

import java.time.Clock;
import java.util.Locale;

import org.springframework.stereotype.Component;

import com.example.fraud.common.event.TransactionEvent;
import com.example.fraud.common.pii.PiiMasking;

/** Normalises codes, masks the IP address and stamps the received time. Pure apart from the clock. */
@Component
public class TransactionEnricher {

    private final Clock clock;

    public TransactionEnricher(Clock clock) {
        this.clock = clock;
    }

    public TransactionEvent enrich(TransactionEvent raw) {
        String currency = raw.currency() == null ? null : raw.currency().trim().toUpperCase(Locale.ROOT);
        String country = raw.country() == null || raw.country().isBlank()
                ? null : raw.country().trim().toUpperCase(Locale.ROOT);
        return raw.enriched(currency, country, PiiMasking.maskIp(raw.ipAddress()), clock.instant());
    }
}
