package com.ecommerce.auth.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "login_attempts")
public class LoginAttempt extends BaseEntity {

    @Column(nullable = false)
    private String email;

    @Column(name = "ip_address")
    private String ipAddress;

    @Column(nullable = false)
    private boolean success;

    @Column(name = "attempted_at", nullable = false)
    private Instant attemptedAt;

    protected LoginAttempt() {
    }

    public LoginAttempt(String email, String ipAddress, boolean success, Instant attemptedAt) {
        this.email = email;
        this.ipAddress = ipAddress;
        this.success = success;
        this.attemptedAt = attemptedAt;
    }

    public String getEmail() {
        return email;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public boolean isSuccess() {
        return success;
    }

    public Instant getAttemptedAt() {
        return attemptedAt;
    }
}
