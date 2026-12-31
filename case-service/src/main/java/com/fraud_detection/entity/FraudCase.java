package com.fraud_detection.entity;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "cases")
public class FraudCase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;              
    private String transactionId;
    @Enumerated(EnumType.STRING)
    private CaseStatus status;      
    private Double riskScore;
    private String modelVersion;
    @Column(nullable = false)
    @CreationTimestamp
    private Instant createdAt;      
    /** When Kafka confirmed that the agent was told. Only markAnnounced writes it. */
    @Column(updatable = false)
    private Instant announcedAt;
    @Version
    private Long version;
}
