package com.customer_service.dtos;

import java.time.Instant;

public record CustomerResponseDto(
    String customerId,
    String firstName,
    String lastName,
    String email,
    Instant createdAt
) {
}
