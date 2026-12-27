package com.fraud_detection.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;

import com.fraud_detection.client.CustomerClient;
import com.fraud_detection.client.CustomerDto;
import com.fraud_detection.client.ScoreResponse;
import com.fraud_detection.client.ScoringClient;
import com.fraud_detection.dtos.TransactionRequestDto;
import com.fraud_detection.entity.ScoreStatus;
import com.fraud_detection.entity.Transaction;
import com.fraud_detection.repository.TransactionRepository;
import com.fraud_detection.service.TransactionRecorder;

class TransactionConsumerTest {

    private final TransactionRepository repository = mock(TransactionRepository.class);
    private final CustomerClient customerClient = mock(CustomerClient.class);
    private final ScoringClient scoringClient = mock(ScoringClient.class);
    private final TransactionRecorder recorder = mock(TransactionRecorder.class);
    private final TransactionConsumer consumer =
            new TransactionConsumer(repository, customerClient, scoringClient, recorder);

    private final TransactionRequestDto request = new TransactionRequestDto(
            "txn-1", "1234567890123456", "4242", "Corner Shop",
            new BigDecimal("25.50"), "INR", 28.6, 77.2, Instant.parse("2026-01-01T10:00:00Z"));

    @Test
    void savesANewPaymentWithAllItsFields() {
        when(repository.findByTransactionId("txn-1")).thenReturn(Optional.empty());
        when(customerClient.find("1234567890123456"))
                .thenReturn(Optional.of(new CustomerDto("1234567890123456", "Asha", "Rao")));

        consumer.consume(request);

        ArgumentCaptor<Transaction> saved = ArgumentCaptor.forClass(Transaction.class);
        verify(recorder).record(saved.capture());
        assertThat(saved.getValue().getTransactionId()).isEqualTo("txn-1");
        assertThat(saved.getValue().getCustomerId()).isEqualTo("1234567890123456");
        assertThat(saved.getValue().getCardLast4()).isEqualTo("4242");
        assertThat(saved.getValue().getMerchantName()).isEqualTo("Corner Shop");
        assertThat(saved.getValue().getAmount()).isEqualByComparingTo("25.50");
        assertThat(saved.getValue().getCurrency()).isEqualTo("INR");
        assertThat(saved.getValue().getMerchantLat()).isEqualTo(28.6);
        assertThat(saved.getValue().getMerchantLon()).isEqualTo(77.2);
        assertThat(saved.getValue().getOccurredAt()).isEqualTo(Instant.parse("2026-01-01T10:00:00Z"));
        // the fake scoring client answers "nothing", as if Python were down
        assertThat(saved.getValue().getScoreStatus()).isEqualTo(ScoreStatus.PENDING_SCORE);
    }

    @Test
    void savesTheScoreWhenTheModelAnswers() {
        when(repository.findByTransactionId("txn-1")).thenReturn(Optional.empty());
        when(scoringClient.score(request.amount(), request.occurredAt()))
                .thenReturn(Optional.of(new ScoreResponse(0.81, true, "xgb-1")));

        consumer.consume(request);

        ArgumentCaptor<Transaction> saved = ArgumentCaptor.forClass(Transaction.class);
        verify(recorder).record(saved.capture());
        assertThat(saved.getValue().getRiskScore()).isEqualTo(0.81);
        assertThat(saved.getValue().getFlagged()).isTrue();
        assertThat(saved.getValue().getModelVersion()).isEqualTo("xgb-1");
        assertThat(saved.getValue().getScoreStatus()).isEqualTo(ScoreStatus.SCORED);
    }

    @Test
    void skipsAPaymentThatIsAlreadySaved() {
        when(repository.findByTransactionId("txn-1")).thenReturn(Optional.of(new Transaction()));

        consumer.consume(request);

        verify(recorder, never()).record(any());
        verifyNoInteractions(customerClient);
    }

    @Test
    void stillSavesWhenTheCustomerIsNotFound() {
        when(repository.findByTransactionId("txn-1")).thenReturn(Optional.empty());
        when(customerClient.find("1234567890123456")).thenReturn(Optional.empty());

        consumer.consume(request);

        verify(recorder).record(any(Transaction.class));
    }

    @Test
    void ignoresTheErrorWhenAnotherThreadSavedItFirst() {
        when(repository.findByTransactionId("txn-1"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(new Transaction()));
        when(customerClient.find("1234567890123456")).thenReturn(Optional.empty());
        doThrow(new DataIntegrityViolationException("unique"))
                .when(recorder).record(any(Transaction.class));

        assertThatCode(() -> consumer.consume(request)).doesNotThrowAnyException();
    }

    @Test
    void keepsTheErrorWhenThePaymentWasNotSaved() {
        when(repository.findByTransactionId("txn-1")).thenReturn(Optional.empty());
        when(customerClient.find("1234567890123456")).thenReturn(Optional.empty());
        doThrow(new DataIntegrityViolationException("value too long"))
                .when(recorder).record(any(Transaction.class));

        assertThatThrownBy(() -> consumer.consume(request))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
