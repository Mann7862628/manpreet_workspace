package com.example.fraud.scoring.api;

import java.util.List;
import java.util.UUID;

import com.example.fraud.common.event.Decision;
import com.example.fraud.scoring.repository.RiskAssessment;

/** contracts/openapi/scoring-api.v1.yaml#/components/schemas/ScoreResponse */
public record ScoreResponse(
        UUID assessmentId,
        UUID transactionId,
        String externalId,
        double ruleScore,
        Double modelScore,
        double finalScore,
        Decision decision,
        List<String> reasons,
        String modelVersion,
        String rulesetVersion,
        long latencyMs) {

    public static ScoreResponse from(RiskAssessment a) {
        return new ScoreResponse(a.getId(), a.getTransactionId(), a.getExternalId(), a.getRuleScore(),
                a.getModelScore(), a.getFinalScore(), a.getDecision(), a.getReasons(), a.getModelVersion(),
                a.getRulesetVersion(), a.getLatencyMs());
    }
}
