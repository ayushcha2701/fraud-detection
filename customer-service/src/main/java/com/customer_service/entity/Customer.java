package com.customer_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "customers")
@Setter
@Getter
public class Customer {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, unique = true)
    private String customerId;

    @Column(nullable = false)
    private String firstName;
    @Column(nullable = false)
    private String lastName; 
    @Column(nullable = false)
    private String email; 
    @Column(nullable = false)
    @CreationTimestamp 
    private Instant createdAt;
}
