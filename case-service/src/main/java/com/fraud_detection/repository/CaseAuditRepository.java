package com.fraud_detection.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fraud_detection.entity.CaseAudit;

public interface CaseAuditRepository extends JpaRepository<CaseAudit, Long> {
}
