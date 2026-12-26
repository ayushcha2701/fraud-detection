package com.fraud_detection.kafka;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

import com.fraud_detection.dtos.TransactionRequestDto;

class TransactionProducerTest {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, TransactionRequestDto> kafka = mock(KafkaTemplate.class);
    private final TransactionProducer producer = new TransactionProducer(kafka, "transactions");

    private final TransactionRequestDto request = new TransactionRequestDto(
            "txn-1", "1234567890123456", "4242", "Corner Shop",
            new BigDecimal("25.50"), "INR", 28.6, 77.2, Instant.parse("2026-01-01T10:00:00Z"));

    @Test
    void usesCustomerIdAsTheKey() {
        when(kafka.send("transactions", "1234567890123456", request))
                .thenReturn(CompletableFuture.completedFuture(null));

        assertThatCode(() -> producer.publish(request)).doesNotThrowAnyException();

        verify(kafka).send("transactions", "1234567890123456", request);
    }

    @Test
    void throwsWhenKafkaDoesNotAcceptTheMessage() {
        when(kafka.send("transactions", "1234567890123456", request))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("broker down")));

        assertThatThrownBy(() -> producer.publish(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Could not send to Kafka");
    }
}
