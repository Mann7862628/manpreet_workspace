package com.example.fraud.ingestion.service;

import java.util.UUID;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.example.fraud.common.event.TransactionEvent;
import com.example.fraud.common.event.Topics;
import com.example.fraud.common.pii.PiiMasking;
import com.example.fraud.ingestion.api.TransactionIntakeRequest;
import com.example.fraud.ingestion.api.TransactionIntakeResponse;

@Service
public class TransactionIntakeService {

    private static final Logger log = LoggerFactory.getLogger(TransactionIntakeService.class);

    private final KafkaTemplate<String, TransactionEvent> kafkaTemplate;

    public TransactionIntakeService(KafkaTemplate<String, TransactionEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    /** Assigns a transaction id and publishes the raw event, keyed by account for per-account ordering. */
    public TransactionIntakeResponse accept(TransactionIntakeRequest request) {
        rejectCardData(request);
        UUID transactionId = UUID.randomUUID();
        var event = new TransactionEvent(TransactionEvent.SCHEMA_VERSION, transactionId, request.externalId(),
                request.accountId(), request.merchantId(), request.amount(), request.currency(), request.channel(),
                request.deviceId(), request.ipAddress(), request.country(), request.occurredAt(), null);
        kafkaTemplate.send(Topics.TRANSACTIONS_RAW, request.accountId(), event);
        log.debug("Accepted transaction {} for account {}", transactionId, PiiMasking.maskId(request.accountId()));
        return new TransactionIntakeResponse(transactionId, request.externalId());
    }

    private static void rejectCardData(TransactionIntakeRequest r) {
        boolean hasPan = Stream.of(r.externalId(), r.accountId(), r.merchantId(), r.deviceId())
                .anyMatch(PiiMasking::looksLikePan);
        if (hasPan) {
            throw new RejectedTransactionException(
                    "Identifiers must not contain card numbers; tokenise payment credentials before sending");
        }
    }
}
