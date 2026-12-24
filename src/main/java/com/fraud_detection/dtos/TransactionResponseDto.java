package com.fraud_detection.dtos;

public record  TransactionResponseDto(
    String transactionId,
    Status status 
) {

}
