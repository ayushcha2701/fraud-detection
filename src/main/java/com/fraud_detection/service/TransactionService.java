package com.fraud_detection.service;

import org.springframework.stereotype.Service;

import com.fraud_detection.dtos.Status;
import com.fraud_detection.dtos.TransactionRequestDto;
import com.fraud_detection.dtos.TransactionResponseDto;
import com.fraud_detection.kafka.TransactionProducer;

@Service
public class TransactionService{

    
    private final TransactionProducer transactionProducer;

    TransactionService(TransactionProducer transactionProducer){
            this.transactionProducer = transactionProducer;
    }

    public TransactionResponseDto createTransaction(TransactionRequestDto requestDto){
          
           transactionProducer.publish(requestDto);
       
           return new TransactionResponseDto(requestDto.transactionId(), Status.RECEIVED);   
           
    }

     
}
