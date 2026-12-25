package com.fraud_detection.kafka;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.fraud_detection.dtos.TransactionRequestDto;
import com.fraud_detection.entity.Transaction;
import com.fraud_detection.repository.TransactionRepository;

@Component 
public class TransactionConsumer {
    
    private final TransactionRepository transactionRepository;

    TransactionConsumer(TransactionRepository transactionRepository){

            this.transactionRepository = transactionRepository;

    }
    
    @KafkaListener(topics = "${app.kafka.topic}")
    public void consume(TransactionRequestDto requestDto){
           
           if(transactionRepository.findByTransactionId(requestDto.transactionId()).isPresent()){        
                return;
           }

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
           
           try{
            transactionRepository.save(trans);
           }catch (DataIntegrityViolationException ex) {
              if(transactionRepository.findByTransactionId(requestDto.transactionId()).isPresent()){
                return;
              }
              throw ex;
            }
    
        }
}
