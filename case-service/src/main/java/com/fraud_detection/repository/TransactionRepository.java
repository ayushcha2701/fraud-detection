package com.fraud_detection.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fraud_detection.entity.Transaction;

public interface TransactionRepository extends JpaRepository<Transaction, Long>{
    
    Optional<Transaction> findByTransactionId(String id); 
}
