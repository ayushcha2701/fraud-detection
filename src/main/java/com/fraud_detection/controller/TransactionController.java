package com.fraud_detection.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fraud_detection.dtos.TransactionRequestDto;
import com.fraud_detection.dtos.TransactionResponseDto;
import com.fraud_detection.service.TransactionInter;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@RequestMapping("/app")
@RestController
public class TransactionController {
    
       private TransactionInter  transactionInter;

       TransactionController(TransactionInter  transactionInter){
            this.transactionInter = transactionInter;
       }
       
       @PostMapping("/transaction")
       public ResponseEntity<TransactionResponseDto> createTransaction( @RequestBody @Valid TransactionRequestDto requestDto) {
    
                TransactionResponseDto data= transactionInter.createTransaction(requestDto);

                return new ResponseEntity<>(data, HttpStatus.ACCEPTED);
            
       }
       
       
}
