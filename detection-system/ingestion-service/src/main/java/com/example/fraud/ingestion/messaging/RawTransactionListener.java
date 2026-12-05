package com.example.fraud.ingestion.messaging;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.example.fraud.common.event.TransactionEvent;
import com.example.fraud.common.event.Topics;
import com.example.fraud.ingestion.domain.TransactionEnricher;

/** transactions.raw -> enrich -> transactions.enriched */
@Component
public class RawTransactionListener {

    private final TransactionEnricher enricher;
    private final KafkaTemplate<String, TransactionEvent> kafkaTemplate;

    public RawTransactionListener(TransactionEnricher enricher, KafkaTemplate<String, TransactionEvent> kafkaTemplate) {
        this.enricher = enricher;
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(topics = Topics.TRANSACTIONS_RAW)
    public void onRawTransaction(TransactionEvent raw) {
        TransactionEvent enriched = enricher.enrich(raw);
        kafkaTemplate.send(Topics.TRANSACTIONS_ENRICHED, enriched.accountId(), enriched);
    }
}
