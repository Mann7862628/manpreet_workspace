package com.example.fraud.common.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonFormat;

/** Payload on {@code risk.decisions} (contracts/events/risk-decision.v1.schema.json). */
public record RiskDecisionEvent(
        int schemaVersion,
        UUID assessmentId,
        UUID transactionId,
        String externalId,
        String accountId,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount,
        String currency,
        double ruleScore,
        Double modelScore,
        double finalScore,
        Decision decision,
        List<String> reasons,
        String modelVersion,
        String rulesetVersion,
        boolean modelFallback,
        Instant createdAt) {

    public static final int SCHEMA_VERSION = 1;
}
