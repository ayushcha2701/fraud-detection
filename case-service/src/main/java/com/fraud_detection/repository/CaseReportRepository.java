package com.fraud_detection.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fraud_detection.entity.CaseReport;

public interface CaseReportRepository extends JpaRepository<CaseReport, Long> {
    boolean existsByCaseId(Long caseId);
    Optional<CaseReport> findByCaseId(Long caseId);
}
