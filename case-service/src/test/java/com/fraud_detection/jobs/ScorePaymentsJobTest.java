package com.fraud_detection.jobs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.fraud_detection.client.ScoreResponse;
import com.fraud_detection.client.ScoringClient;
import com.fraud_detection.entity.ScoreStatus;
import com.fraud_detection.entity.Transaction;
import com.fraud_detection.repository.TransactionRepository;
import com.fraud_detection.service.TransactionRecorder;

class ScorePaymentsJobTest {

    private static final Instant TIME = Instant.parse("2026-01-01T23:30:00Z");

    private final TransactionRepository transactions = mock(TransactionRepository.class);
    private final ScoringClient scoringClient = mock(ScoringClient.class);
    private final TransactionRecorder recorder = mock(TransactionRecorder.class);
    private final ScorePaymentsJob job = new ScorePaymentsJob(transactions, scoringClient, recorder);

    @Test
    void savesTheScoreWhenTheModelIsBack() {
        Transaction payment = waiting("txn-1");
        when(scoringClient.score(payment.getAmount(), TIME))
                .thenReturn(Optional.of(new ScoreResponse(0.9, true, "xgb-1")));

        job.run();

        verify(recorder).record(payment);
        assertThat(payment.getScoreStatus()).isEqualTo(ScoreStatus.SCORED);
        assertThat(payment.getRiskScore()).isEqualTo(0.9);
        assertThat(payment.getFlagged()).isTrue();
        assertThat(payment.getModelVersion()).isEqualTo("xgb-1");
    }

    @Test
    void keepsWaitingWhileTheModelIsDown() {
        Transaction payment = waiting("txn-1");
        when(scoringClient.score(any(), any())).thenReturn(Optional.empty());

        job.run();

        verify(recorder, never()).record(any());
        assertThat(payment.getScoreStatus()).isEqualTo(ScoreStatus.PENDING_SCORE);
    }

    @Test
    void oneBadPaymentDoesNotStopTheNext() {
        Transaction bad = payment("txn-1");
        Transaction good = payment("txn-2");
        when(transactions.findTop50ByScoreStatusOrderById(ScoreStatus.PENDING_SCORE)).thenReturn(List.of(bad, good));
        when(scoringClient.score(any(), any())).thenReturn(Optional.of(new ScoreResponse(0.9, true, "xgb-1")));
        doThrow(new IllegalStateException("database")).when(recorder).record(bad);

        job.run();

        verify(recorder).record(good);
    }

    private Transaction waiting(String id) {
        Transaction payment = payment(id);
        when(transactions.findTop50ByScoreStatusOrderById(ScoreStatus.PENDING_SCORE)).thenReturn(List.of(payment));
        return payment;
    }

    private Transaction payment(String id) {
        Transaction payment = new Transaction();
        payment.setTransactionId(id);
        payment.setAmount(new BigDecimal("900.00"));
        payment.setOccurredAt(TIME);
        payment.setScoreStatus(ScoreStatus.PENDING_SCORE);
        return payment;
    }
}
