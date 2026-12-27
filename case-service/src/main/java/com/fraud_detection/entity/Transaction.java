package com.fraud_detection.entity;

import java.math.BigDecimal;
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
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, unique = true)
    private String transactionId;
    
    @Column(nullable = false)
    private String customerId;
    
    @Column(nullable = false)
    private String cardLast4;
    
    @Column(nullable = false)
    private String merchantName;
    
    @Column(nullable = false)
    private BigDecimal amount;
    
    @Column(nullable = false)
    private String currency ;
    
    @Column(nullable = false)
    private Double merchantLat;
    
    @Column(nullable = false)
    private Double merchantLon;
    
    @Column(nullable = false)
    private Instant occurredAt ;

    private Double riskScore;
    private Boolean flagged;
    private String modelVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ScoreStatus scoreStatus;

    @Column(nullable = false)
    @CreationTimestamp
    private Instant createdAt ;

}
