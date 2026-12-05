package com.ecommerce.auth.repository;

import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ecommerce.auth.entity.LoginAttempt;

public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, Long> {

    long countByEmailIgnoreCaseAndSuccessFalseAndAttemptedAtAfter(String email, Instant since);
}
