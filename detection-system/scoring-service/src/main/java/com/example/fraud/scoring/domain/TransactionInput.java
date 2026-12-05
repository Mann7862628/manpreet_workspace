package com.example.fraud.scoring.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.example.fraud.common.event.Channel;
import com.example.fraud.common.event.TransactionEvent;

/** A transaction to score, from either the sync API or transactions.enriched. ipAddress is already masked. */
public record TransactionInput(
        UUID transactionId,
        String externalId,
        String accountId,
        String merchantId,
        BigDecimal amount,
        String currency,
        Channel channel,
        String deviceId,
        String maskedIpAddress,
        String country,
        Instant occurredAt) {

    public static TransactionInput from(TransactionEvent e) {
        return new TransactionInput(e.transactionId(), e.externalId(), e.accountId(), e.merchantId(), e.amount(),
                e.currency(), e.channel(), e.deviceId(), e.ipAddress(), e.country(), e.occurredAt());
    }
}
