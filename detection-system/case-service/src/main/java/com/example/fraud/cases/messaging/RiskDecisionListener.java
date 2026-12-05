package com.example.fraud.cases.messaging;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.example.fraud.cases.service.CaseService;
import com.example.fraud.common.event.RiskDecisionEvent;
import com.example.fraud.common.event.Topics;

@Component
public class RiskDecisionListener {

    private final CaseService caseService;

    public RiskDecisionListener(CaseService caseService) {
        this.caseService = caseService;
    }

    @KafkaListener(topics = Topics.RISK_DECISIONS)
    public void onRiskDecision(RiskDecisionEvent event) {
        caseService.openIfNeeded(event);
    }
}
