package com.example.fraud.scoring.messaging;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.example.fraud.common.event.RiskDecisionEvent;
import com.example.fraud.common.event.Topics;
import com.example.fraud.scoring.domain.TransactionInput;
import com.example.fraud.scoring.repository.RiskAssessment;

/** Publishes every assessment to risk.decisions, keyed by account. */
@Component
public class DecisionPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public DecisionPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(RiskAssessment a, TransactionInput txn) {
        var event = new RiskDecisionEvent(RiskDecisionEvent.SCHEMA_VERSION, a.getId(), a.getTransactionId(),
                a.getExternalId(), txn.accountId(), txn.amount(), txn.currency(), a.getRuleScore(), a.getModelScore(),
                a.getFinalScore(), a.getDecision(), a.getReasons(), a.getModelVersion(), a.getRulesetVersion(),
                a.isModelFallback(), a.getCreatedAt());
        kafkaTemplate.send(Topics.RISK_DECISIONS, txn.accountId(), event);
    }
}
