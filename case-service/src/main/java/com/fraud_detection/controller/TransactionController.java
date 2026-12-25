package com.fraud_detection.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fraud_detection.dtos.TransactionRequestDto;
import com.fraud_detection.dtos.TransactionResponseDto;
import com.fraud_detection.service.TransactionService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@RequestMapping("transactions")
@RestController
public class TransactionController {

       private final TransactionService transactionService;
       
       TransactionController(TransactionService transactionService){
                 this.transactionService = transactionService;
       }
       
       @PostMapping("")
       public ResponseEntity<TransactionResponseDto> createTransaction( @RequestBody @Valid TransactionRequestDto requestDto) {
               
                TransactionResponseDto data = transactionService.createTransaction(requestDto);

                return new ResponseEntity<>(data, HttpStatus.ACCEPTED);
            
       }
       
       
}
