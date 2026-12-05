package com.example.fraud.ingestion.api;

import java.util.UUID;

public record TransactionIntakeResponse(UUID transactionId, String externalId) {
}
