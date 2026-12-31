package com.fraud_detection.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fraud_detection.entity.ScoreStatus;
import com.fraud_detection.entity.Transaction;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long>{
    
    Optional<Transaction> findByTransactionId(String id); 
    List<Transaction> findTop20ByCustomerIdOrderByOccurredAtDesc(String customerId);
    List<Transaction> findTop50ByScoreStatusOrderById(ScoreStatus scoreStatus);
    long countByMerchantName(String merchantName);
    long countByMerchantNameAndFlaggedTrue(String merchantName);
}
