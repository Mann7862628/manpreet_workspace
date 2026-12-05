package com.example.fraud.cases.repository;

import java.time.Instant;
import java.util.UUID;

import com.example.fraud.common.event.LabelSource;
import com.example.fraud.common.event.LabelValue;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Ground-truth label for a transaction; what model training uses. */
@Entity
@Table(name = "labels")
public class Label {

    @Id
    private UUID id;

    @Column(name = "transaction_id", nullable = false)
    private UUID transactionId;

    @Column(name = "case_id")
    private UUID caseId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LabelValue label;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LabelSource source;

    @Column(name = "labelled_at", nullable = false)
    private Instant labelledAt;

    protected Label() {
    }

    public Label(UUID id, UUID transactionId, UUID caseId, LabelValue label, LabelSource source, Instant labelledAt) {
        this.id = id;
        this.transactionId = transactionId;
        this.caseId = caseId;
        this.label = label;
        this.source = source;
        this.labelledAt = labelledAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTransactionId() {
        return transactionId;
    }

    public UUID getCaseId() {
        return caseId;
    }

    public LabelValue getLabel() {
        return label;
    }

    public LabelSource getSource() {
        return source;
    }

    public Instant getLabelledAt() {
        return labelledAt;
    }
}
