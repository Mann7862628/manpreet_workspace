package com.example.fraud.cases.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.ColumnTransformer;

import com.example.fraud.cases.domain.CaseStatus;
import com.example.fraud.cases.domain.Resolution;
import com.example.fraud.common.event.Decision;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** A review case for one risk assessment. Named FraudCase because "case" is a Java keyword. */
@Entity
@Table(name = "cases")
public class FraudCase {

    @Id
    private UUID id;

    @Column(name = "assessment_id", nullable = false, unique = true)
    private UUID assessmentId;

    @Column(name = "transaction_id", nullable = false)
    private UUID transactionId;

    @Column(name = "account_id", nullable = false)
    private String accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Decision decision;

    @Column(name = "final_score", nullable = false)
    private double finalScore;

    @Convert(converter = JsonStringListConverter.class)
    @ColumnTransformer(write = "?::jsonb")
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<String> reasons;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CaseStatus status;

    private String assignee;

    @Enumerated(EnumType.STRING)
    private Resolution resolution;

    @Column(length = 2000)
    private String notes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    protected FraudCase() {
    }

    @SuppressWarnings("java:S107")
    public FraudCase(UUID id, UUID assessmentId, UUID transactionId, String accountId, Decision decision,
            double finalScore, List<String> reasons, Instant createdAt) {
        this.id = id;
        this.assessmentId = assessmentId;
        this.transactionId = transactionId;
        this.accountId = accountId;
        this.decision = decision;
        this.finalScore = finalScore;
        this.reasons = List.copyOf(reasons);
        this.status = CaseStatus.OPEN;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public void assign(String assignee, Instant now) {
        requireNotClosed();
        this.assignee = assignee;
        this.status = CaseStatus.IN_REVIEW;
        this.updatedAt = now;
    }

    public void resolve(Resolution resolution, String notes, Instant now) {
        requireNotClosed();
        this.resolution = resolution;
        this.notes = notes;
        this.status = CaseStatus.CLOSED;
        this.updatedAt = now;
    }

    private void requireNotClosed() {
        if (status == CaseStatus.CLOSED) {
            throw new IllegalStateException("Case " + id + " is already closed");
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getAssessmentId() {
        return assessmentId;
    }

    public UUID getTransactionId() {
        return transactionId;
    }

    public String getAccountId() {
        return accountId;
    }

    public Decision getDecision() {
        return decision;
    }

    public double getFinalScore() {
        return finalScore;
    }

    public List<String> getReasons() {
        return reasons;
    }

    public CaseStatus getStatus() {
        return status;
    }

    public String getAssignee() {
        return assignee;
    }

    public Resolution getResolution() {
        return resolution;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
