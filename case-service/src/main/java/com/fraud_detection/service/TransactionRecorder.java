package com.fraud_detection.service;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fraud_detection.entity.CaseStatus;
import com.fraud_detection.entity.FraudCase;
import com.fraud_detection.entity.Transaction;
import com.fraud_detection.repository.FraudCaseRepository;
import com.fraud_detection.repository.TransactionRepository;
import com.fraud_detection.kafka.CaseOpened;


@Service
public class TransactionRecorder {

    final private TransactionRepository  transactionRepository; 
    final private FraudCaseRepository fraudCaseRepository;
    final private ApplicationEventPublisher  applicationEventPublisher;

    TransactionRecorder(TransactionRepository  transactionRepository, FraudCaseRepository fraudCaseRepository, ApplicationEventPublisher applicationEventPublisher){
           this.transactionRepository = transactionRepository;
           this.fraudCaseRepository = fraudCaseRepository;
           this.applicationEventPublisher = applicationEventPublisher;
    }
    

    @Transactional
    public void record(Transaction trans) {
        
        transactionRepository.save(trans);

        if(Boolean.TRUE.equals(trans.getFlagged())){
               FraudCase fraudCase = new FraudCase();
               fraudCase.setTransactionId(trans.getTransactionId());
               fraudCase.setStatus(CaseStatus.OPEN);
               fraudCase.setRiskScore(trans.getRiskScore());
               fraudCase.setModelVersion(trans.getModelVersion());
               fraudCaseRepository.save(fraudCase);
               applicationEventPublisher.publishEvent(new CaseOpened(fraudCase.getId()));
        }
}
}
