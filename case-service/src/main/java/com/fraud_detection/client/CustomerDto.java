package com.fraud_detection.client;


public record CustomerDto(
    String customerId,
    String firstName,
    String lastName
) {
}
