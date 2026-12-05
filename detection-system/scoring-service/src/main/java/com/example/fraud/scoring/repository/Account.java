package com.example.fraud.scoring.repository;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Minimal account snapshot used for features. The owning system stays the source of truth.
 * TODO: decide how accounts are synced in (event feed or batch).
 */
@Entity
@Table(name = "accounts")
public class Account {

    @Id
    private String id;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    private String country;

    @Column(name = "risk_tier")
    private String riskTier;

    protected Account() {
    }

    public Account(String id, Instant createdAt, String country, String riskTier) {
        this.id = id;
        this.createdAt = createdAt;
        this.country = country;
        this.riskTier = riskTier;
    }

    public String getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getCountry() {
        return country;
    }

    public String getRiskTier() {
        return riskTier;
    }
}
