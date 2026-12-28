package com.fraud_detection.entity;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "case_audit")
public class CaseAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long caseId;
    private String actorId;
    private String actorName;
    @Enumerated(EnumType.STRING)
    private CaseStatus statusBefore;
    @Enumerated(EnumType.STRING)
    private CaseStatus statusAfter;
    private String reason;
    private String modelVersion;
    private String agentModel;
    private String promptVersion;
    @CreationTimestamp
    private Instant createdAt;
}
