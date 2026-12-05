package com.example.fraud.common.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * Payload on {@code transactions.raw} and {@code transactions.enriched}
 * (contracts/events/transaction.v1.schema.json). Never carries card numbers or CVV.
 */
public record TransactionEvent(
        int schemaVersion,
        UUID transactionId,
        String externalId,
        String accountId,
        String merchantId,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount,
        String currency,
        Channel channel,
        String deviceId,
        String ipAddress,
        String country,
        Instant occurredAt,
        Instant receivedAt) {

    public static final int SCHEMA_VERSION = 1;

    /** Copy with enrichment fields replaced. */
    public TransactionEvent enriched(String normalisedCurrency, String normalisedCountry, String maskedIp,
            Instant received) {
        return new TransactionEvent(schemaVersion, transactionId, externalId, accountId, merchantId, amount,
                normalisedCurrency, channel, deviceId, maskedIp, normalisedCountry, occurredAt, received);
    }
}
