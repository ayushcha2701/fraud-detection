package com.fraud_detection.repository;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import com.fraud_detection.entity.CaseStatus;
import com.fraud_detection.entity.FraudCase;

public interface FraudCaseRepository extends JpaRepository<FraudCase, Long> {
    boolean existsByTransactionId(String transactionId);
    List<FraudCase> findTop50ByStatusOrderByRiskScoreDesc(CaseStatus status);
    List<FraudCase> findTop50ByAnnouncedAtIsNullAndCreatedAtBeforeOrderById(Instant time);

    /** Leaves the version alone, so a reviewer who has the case open can still decide. */
    @Transactional
    @Modifying
    @Query(value = "UPDATE cases SET announced_at = :time WHERE id = :caseId", nativeQuery = true)
    void markAnnounced(Long caseId, Instant time);
}
