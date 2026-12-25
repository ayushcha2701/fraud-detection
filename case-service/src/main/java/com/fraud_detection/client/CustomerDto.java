package com.fraud_detection.client;

// Only the fields this app needs. Extra fields in the reply are ignored.
public record CustomerDto(
    String customerId,
    String firstName,
    String lastName
) {
}
