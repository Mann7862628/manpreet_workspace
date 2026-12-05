package com.example.fraud.scoring.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRecordRepository extends JpaRepository<TransactionRecord, UUID> {
}
