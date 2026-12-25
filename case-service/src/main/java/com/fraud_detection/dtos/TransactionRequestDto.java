package com.fraud_detection.dtos;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record TransactionRequestDto(
    
    @NotBlank
    @Size(max =64)
    String transactionId,

    @NotBlank
    @Size(max =64)
    String customerId,	
    
    @NotNull
    @Pattern(regexp = "\\d{4}")
    String cardLast4, 
    
    @NotBlank
    @Size(max = 255)
    String merchantName,

    @NotNull
    @Positive
    @Digits(integer = 17, fraction = 2)
    BigDecimal amount,

    @NotNull
    @Pattern(regexp="[A-Z]{3}")
    String currency,
    
    @NotNull
    @DecimalMin("-90.0")
    @DecimalMax("90.0")
    Double merchantLat,
     
    @NotNull
    @DecimalMin("-180.0")
    @DecimalMax("180.0")
    Double merchantLon,

    @NotNull
    @PastOrPresent
    Instant occurredAt
) {

}
