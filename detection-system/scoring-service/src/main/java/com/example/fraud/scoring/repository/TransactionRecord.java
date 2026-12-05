package com.example.fraud.scoring.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.example.fraud.common.event.Channel;
import com.example.fraud.scoring.domain.TransactionInput;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Stored transaction. ip_address holds the masked value only. */
@Entity
@Table(name = "transactions")
public class TransactionRecord {

    @Id
    private UUID id;

    @Column(name = "external_id", nullable = false, unique = true)
    private String externalId;

    @Column(name = "account_id", nullable = false)
    private String accountId;

    @Column(name = "merchant_id")
    private String merchantId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Channel channel;

    @Column(name = "device_id")
    private String deviceId;

    @Column(name = "ip_address")
    private String ipAddress;

    @Column(length = 2)
    private String country;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    protected TransactionRecord() {
    }

    public static TransactionRecord from(TransactionInput in, Instant receivedAt) {
        var t = new TransactionRecord();
        t.id = in.transactionId();
        t.externalId = in.externalId();
        t.accountId = in.accountId();
        t.merchantId = in.merchantId();
        t.amount = in.amount();
        t.currency = in.currency();
        t.channel = in.channel();
        t.deviceId = in.deviceId();
        t.ipAddress = in.maskedIpAddress();
        t.country = in.country();
        t.occurredAt = in.occurredAt();
        t.receivedAt = receivedAt;
        return t;
    }

    public UUID getId() {
        return id;
    }

    public String getExternalId() {
        return externalId;
    }

    public String getAccountId() {
        return accountId;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
