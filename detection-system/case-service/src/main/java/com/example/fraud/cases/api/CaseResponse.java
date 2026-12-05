package com.example.fraud.cases.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.example.fraud.cases.domain.CaseStatus;
import com.example.fraud.cases.domain.Resolution;
import com.example.fraud.cases.repository.FraudCase;
import com.example.fraud.common.event.Decision;

public record CaseResponse(
        UUID id,
        UUID assessmentId,
        UUID transactionId,
        String accountId,
        Decision decision,
        double finalScore,
        List<String> reasons,
        CaseStatus status,
        String assignee,
        Resolution resolution,
        String notes,
        Instant createdAt,
        Instant updatedAt) {

    public static CaseResponse from(FraudCase c) {
        return new CaseResponse(c.getId(), c.getAssessmentId(), c.getTransactionId(), c.getAccountId(),
                c.getDecision(), c.getFinalScore(), c.getReasons(), c.getStatus(), c.getAssignee(), c.getResolution(),
                c.getNotes(), c.getCreatedAt(), c.getUpdatedAt());
    }
}
