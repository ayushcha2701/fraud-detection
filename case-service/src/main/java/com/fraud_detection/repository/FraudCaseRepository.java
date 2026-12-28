package com.fraud_detection.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fraud_detection.entity.CaseStatus;
import com.fraud_detection.entity.FraudCase;

public interface FraudCaseRepository extends JpaRepository<FraudCase, Long> {
    boolean existsByTransactionId(String transactionId);
    List<FraudCase> findTop50ByStatusOrderByRiskScoreDesc(CaseStatus status);
}
