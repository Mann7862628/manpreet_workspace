package com.example.fraud.common.event;

import java.time.Instant;
import java.util.UUID;

/** Payload on {@code cases.labels} (contracts/events/case-label.v1.schema.json). */
public record CaseLabelEvent(
        int schemaVersion,
        UUID transactionId,
        UUID caseId,
        LabelValue label,
        LabelSource source,
        Instant labelledAt) {

    public static final int SCHEMA_VERSION = 1;
}
