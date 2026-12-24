package com.fraud_detection.service;

import java.time.Instant;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.fraud_detection.dtos.Status;
import com.fraud_detection.dtos.TransactionRequestDto;
import com.fraud_detection.dtos.TransactionResponseDto;
import com.fraud_detection.entity.Transaction;
import com.fraud_detection.repository.TransactionRepository;



@Service
public class TransactionService implements TransactionInter {

    private TransactionRepository transactionRepository;

    TransactionService(TransactionRepository transactionRepository){
        this.transactionRepository = transactionRepository;
    }

    @Override
    public TransactionResponseDto createTransaction(TransactionRequestDto requestDto){
          
           String id  = requestDto.transactionId();

           if(transactionRepository.findByTransactionId(id).isPresent()){        
                return new TransactionResponseDto(id, Status.DUPLICATE);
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
              if(transactionRepository.findByTransactionId(id).isPresent()){
                return new TransactionResponseDto(requestDto.transactionId(), Status.DUPLICATE);
              }
              throw ex;
            }
           return new TransactionResponseDto(id, Status.RECEIVED);   
           
    }

     
}
