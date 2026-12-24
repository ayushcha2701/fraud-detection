package com.fraud_detection.service;

import com.fraud_detection.dtos.TransactionRequestDto;
import com.fraud_detection.dtos.TransactionResponseDto;

/**
 * TransactionInter
 */
public interface TransactionInter {
   public TransactionResponseDto createTransaction(TransactionRequestDto requestDto);
}
