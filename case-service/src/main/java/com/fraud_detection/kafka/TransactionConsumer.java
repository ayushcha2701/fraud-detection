package com.fraud_detection.kafka;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.fraud_detection.dtos.TransactionRequestDto;
import com.fraud_detection.entity.Transaction;
import com.fraud_detection.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.fraud_detection.client.CustomerClient;
import com.fraud_detection.client.ScoringClient;
import com.fraud_detection.entity.ScoreStatus;
import com.fraud_detection.service.TransactionRecorder;

@Component 
public class TransactionConsumer {
    
    private final TransactionRepository transactionRepository;
    private static final Logger log = LoggerFactory.getLogger(TransactionConsumer.class);
    private final CustomerClient customerClient;
    private final ScoringClient scoringClient;
    private final TransactionRecorder transactionRecorder ;
    TransactionConsumer(TransactionRepository transactionRepository, CustomerClient customerClient,
                  ScoringClient scoringClient, TransactionRecorder transactionRecorder){

            this.transactionRepository = transactionRepository;
            this.customerClient = customerClient;
            this.scoringClient = scoringClient;
            this.transactionRecorder = transactionRecorder;
    }
    
    @KafkaListener(topics = "${app.kafka.topic}")
    public void consume(TransactionRequestDto requestDto){
           
           if(transactionRepository.findByTransactionId(requestDto.transactionId()).isPresent()){        
                return;
           }
           
           boolean known = customerClient.find(requestDto.customerId()).isPresent();
           log.info("transaction {} customer known: {}", requestDto.transactionId(), known);
           
           Transaction trans = new Transaction();
           trans.setAmount(requestDto.amount());
           trans.setCardLast4(requestDto.cardLast4());
           trans.setCurrency(requestDto.currency());
           trans.setCustomerId(requestDto.customerId());
           trans.setOccurredAt(requestDto.occurredAt());
           trans.setTransactionId(requestDto.transactionId());
           trans.setMerchantLat(requestDto.merchantLat());
           trans.setMerchantLon(requestDto.merchantLon());
           trans.setMerchantName(requestDto.merchantName());
           var result = scoringClient.score(requestDto.amount(), requestDto.occurredAt());
           if (result.isPresent()) {
              var score = result.get();
              trans.setRiskScore(score.score());
              trans.setFlagged(score.flagged());
              trans.setModelVersion(score.modelVersion());
              trans.setScoreStatus(ScoreStatus.SCORED);
           } else {
              trans.setScoreStatus(ScoreStatus.PENDING_SCORE);
           }
           try{
            transactionRecorder.record(trans);
           }catch (DataIntegrityViolationException ex) {
              if(transactionRepository.findByTransactionId(requestDto.transactionId()).isPresent()){
                return;
              }
              throw ex;
            }

        }
}
