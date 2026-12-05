package com.example.fraud.cases.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LabelRepository extends JpaRepository<Label, UUID> {

    List<Label> findByTransactionId(UUID transactionId);
}
