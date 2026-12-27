package com.fraud_detection.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fraud_detection.entity.FraudCase;

public interface FraudCaseRepository extends JpaRepository<FraudCase, Long> {
    boolean existsByTransactionId(String transactionId);
}
