package com.example.fraud.cases.api;

import java.time.Instant;
import java.util.UUID;

import com.example.fraud.cases.repository.Label;
import com.example.fraud.common.event.LabelSource;
import com.example.fraud.common.event.LabelValue;

public record LabelResponse(UUID id, UUID transactionId, UUID caseId, LabelValue label, LabelSource source,
        Instant labelledAt) {

    public static LabelResponse from(Label l) {
        return new LabelResponse(l.getId(), l.getTransactionId(), l.getCaseId(), l.getLabel(), l.getSource(),
                l.getLabelledAt());
    }
}
