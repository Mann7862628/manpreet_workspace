package com.example.fraud.cases.messaging;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.example.fraud.cases.repository.Label;
import com.example.fraud.common.event.CaseLabelEvent;
import com.example.fraud.common.event.Topics;

/** Publishes labels to cases.labels, keyed by transaction. */
@Component
public class LabelPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public LabelPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(Label label) {
        var event = new CaseLabelEvent(CaseLabelEvent.SCHEMA_VERSION, label.getTransactionId(), label.getCaseId(),
                label.getLabel(), label.getSource(), label.getLabelledAt());
        kafkaTemplate.send(Topics.CASES_LABELS, label.getTransactionId().toString(), event);
    }
}
