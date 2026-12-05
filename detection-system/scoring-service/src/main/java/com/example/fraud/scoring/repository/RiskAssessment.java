package com.example.fraud.scoring.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.ColumnTransformer;

import com.example.fraud.common.event.Decision;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One scoring outcome. model_version and ruleset_version make every decision reproducible. */
@Entity
@Table(name = "risk_assessments")
public class RiskAssessment {

    @Id
    private UUID id;

    @Column(name = "transaction_id", nullable = false)
    private UUID transactionId;

    @Column(name = "external_id", nullable = false, unique = true)
    private String externalId;

    @Column(name = "rule_score", nullable = false)
    private double ruleScore;

    @Column(name = "model_score")
    private Double modelScore;

    @Column(name = "final_score", nullable = false)
    private double finalScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Decision decision;

    @Column(name = "model_version", nullable = false)
    private String modelVersion;

    @Column(name = "ruleset_version", nullable = false)
    private String rulesetVersion;

    @Column(name = "model_fallback", nullable = false)
    private boolean modelFallback;

    @Convert(converter = JsonStringListConverter.class)
    @ColumnTransformer(write = "?::jsonb")
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<String> reasons;

    @Column(name = "latency_ms", nullable = false)
    private long latencyMs;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected RiskAssessment() {
    }

    @SuppressWarnings("java:S107")
    public RiskAssessment(UUID id, UUID transactionId, String externalId, double ruleScore, Double modelScore,
            double finalScore, Decision decision, String modelVersion, String rulesetVersion, boolean modelFallback,
            List<String> reasons, long latencyMs, Instant createdAt) {
        this.id = id;
        this.transactionId = transactionId;
        this.externalId = externalId;
        this.ruleScore = ruleScore;
        this.modelScore = modelScore;
        this.finalScore = finalScore;
        this.decision = decision;
        this.modelVersion = modelVersion;
        this.rulesetVersion = rulesetVersion;
        this.modelFallback = modelFallback;
        this.reasons = List.copyOf(reasons);
        this.latencyMs = latencyMs;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTransactionId() {
        return transactionId;
    }

    public String getExternalId() {
        return externalId;
    }

    public double getRuleScore() {
        return ruleScore;
    }

    public Double getModelScore() {
        return modelScore;
    }

    public double getFinalScore() {
        return finalScore;
    }

    public Decision getDecision() {
        return decision;
    }

    public String getModelVersion() {
        return modelVersion;
    }

    public String getRulesetVersion() {
        return rulesetVersion;
    }

    public boolean isModelFallback() {
        return modelFallback;
    }

    public List<String> getReasons() {
        return reasons;
    }

    public long getLatencyMs() {
        return latencyMs;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
