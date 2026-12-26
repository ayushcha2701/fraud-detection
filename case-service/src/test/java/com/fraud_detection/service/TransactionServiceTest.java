package com.fraud_detection.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.fraud_detection.dtos.Status;
import com.fraud_detection.dtos.TransactionRequestDto;
import com.fraud_detection.dtos.TransactionResponseDto;
import com.fraud_detection.kafka.TransactionProducer;

class TransactionServiceTest {

    private final TransactionProducer producer = mock(TransactionProducer.class);
    private final TransactionService service = new TransactionService(producer);

    private final TransactionRequestDto request = new TransactionRequestDto(
            "txn-1", "1234567890123456", "4242", "Corner Shop",
            new BigDecimal("25.50"), "INR", 28.6, 77.2, Instant.parse("2026-01-01T10:00:00Z"));

    @Test
    void sendsToKafkaAndReturnsReceived() {
        TransactionResponseDto response = service.createTransaction(request);

        verify(producer).publish(request);
        assertThat(response.transactionId()).isEqualTo("txn-1");
        assertThat(response.status()).isEqualTo(Status.RECEIVED);
    }

    @Test
    void doesNotSayReceivedWhenKafkaFails() {
        doThrow(new IllegalStateException("Kafka is down")).when(producer).publish(request);

        assertThatThrownBy(() -> service.createTransaction(request))
                .isInstanceOf(IllegalStateException.class);
    }
}
