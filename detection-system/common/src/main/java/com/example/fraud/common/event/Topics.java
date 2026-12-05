package com.example.fraud.common.event;

/** Kafka topic names. See contracts/events for the payload schemas. */
public final class Topics {

    public static final String TRANSACTIONS_RAW = "transactions.raw";
    public static final String TRANSACTIONS_ENRICHED = "transactions.enriched";
    public static final String RISK_DECISIONS = "risk.decisions";
    public static final String CASES_LABELS = "cases.labels";

    private Topics() {
    }
}
