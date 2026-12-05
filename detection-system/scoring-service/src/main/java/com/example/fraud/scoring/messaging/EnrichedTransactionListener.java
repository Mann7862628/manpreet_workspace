package com.example.fraud.scoring.messaging;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.example.fraud.common.event.TransactionEvent;
import com.example.fraud.common.event.Topics;
import com.example.fraud.scoring.domain.TransactionInput;
import com.example.fraud.scoring.service.ScoringService;

/** Asynchronous scoring path: transactions.enriched -> score -> risk.decisions. */
@Component
public class EnrichedTransactionListener {

    private final ScoringService scoringService;

    public EnrichedTransactionListener(ScoringService scoringService) {
        this.scoringService = scoringService;
    }

    @KafkaListener(topics = Topics.TRANSACTIONS_ENRICHED)
    public void onEnrichedTransaction(TransactionEvent event) {
        scoringService.score(TransactionInput.from(event));
    }
}
