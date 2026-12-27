package com.fraud_detection.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.fraud_detection.entity.CaseStatus;
import com.fraud_detection.entity.FraudCase;
import com.fraud_detection.entity.Transaction;
import com.fraud_detection.repository.FraudCaseRepository;
import com.fraud_detection.repository.TransactionRepository;

class TransactionRecorderTest {

    private final TransactionRepository transactions = mock(TransactionRepository.class);
    private final FraudCaseRepository cases = mock(FraudCaseRepository.class);
    private final TransactionRecorder recorder = new TransactionRecorder(transactions, cases);

    @Test
    void savesThePaymentAndOpensACaseWhenFlagged() {
        Transaction payment = payment(true, 0.81);

        recorder.record(payment);

        verify(transactions).save(payment);
        ArgumentCaptor<FraudCase> opened = ArgumentCaptor.forClass(FraudCase.class);
        verify(cases).save(opened.capture());
        assertThat(opened.getValue().getTransactionId()).isEqualTo("txn-1");
        assertThat(opened.getValue().getStatus()).isEqualTo(CaseStatus.OPEN);
        assertThat(opened.getValue().getRiskScore()).isEqualTo(0.81);
        assertThat(opened.getValue().getModelVersion()).isEqualTo("xgb-1");
    }

    @Test
    void opensNoCaseWhenNotFlagged() {
        Transaction payment = payment(false, 0.004);

        recorder.record(payment);

        verify(transactions).save(payment);
        verify(cases, never()).save(any(FraudCase.class));
    }

    @Test
    void opensNoCaseWhenThereIsNoScoreYet() {
        Transaction payment = payment(null, null);

        recorder.record(payment);

        verify(transactions).save(payment);
        verify(cases, never()).save(any(FraudCase.class));
    }

    private Transaction payment(Boolean flagged, Double score) {
        Transaction payment = new Transaction();
        payment.setTransactionId("txn-1");
        payment.setFlagged(flagged);
        payment.setRiskScore(score);
        payment.setModelVersion(score == null ? null : "xgb-1");
        return payment;
    }
}
