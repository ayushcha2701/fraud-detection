package com.fraud_detection.tool;

import java.math.BigDecimal;
import java.time.Instant;

public record PastPayment(

    String transactionId,
    BigDecimal amount,
    String merchantName,
    Instant occurredAt
) {

}
