package com.example.fraud.cases.repository;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.fraud.cases.domain.CaseStatus;

public interface FraudCaseRepository extends JpaRepository<FraudCase, UUID> {

    boolean existsByAssessmentId(UUID assessmentId);

    Page<FraudCase> findByStatus(CaseStatus status, Pageable pageable);
}
