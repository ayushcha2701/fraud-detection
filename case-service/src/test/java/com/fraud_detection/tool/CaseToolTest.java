package com.fraud_detection.tool;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.fraud_detection.entity.FraudCase;
import com.fraud_detection.entity.Transaction;
import com.fraud_detection.exception.CaseDoesNotExist;
import com.fraud_detection.exception.NoTransactionExist;
import com.fraud_detection.repository.FraudCaseRepository;
import com.fraud_detection.repository.TransactionRepository;

/*
 * Tests for the three tools the agent can call.
 *
 * There is no database here. The two repositories are "mocks": fake objects.
 * when(...).thenReturn(...) means "if someone asks this, answer that".
 *
 * Each test has three parts:
 *   1. prepare the fake answers
 *   2. call the tool
 *   3. check the result
 */
class CaseToolTest {

    private final FraudCaseRepository cases = mock(FraudCaseRepository.class);
    private final TransactionRepository transactions = mock(TransactionRepository.class);
    private final CaseTool tool = new CaseTool(cases, transactions);

    // The tool gets only a case number. It must find the shop by itself.
    @Test
    void givesThePaymentCountsOfTheShopInTheCase() {
        caseSevenIsAboutPayment(payment("txn-1", "cust-1", "Corner Shop"));
        when(transactions.countByMerchantName("Corner Shop")).thenReturn(5L);
        when(transactions.countByMerchantNameAndFlaggedTrue("Corner Shop")).thenReturn(4L);

        MerchantDetails details = tool.merchantDetails(7L);

        // 5 and 4 are different on purpose: if the two counts are swapped, this fails.
        assertThat(details).isEqualTo(new MerchantDetails("Corner Shop", 5L, 4L));
    }

    // The customer comes from the case, so the agent cannot choose another customer.
    @Test
    void givesTheHistoryOfTheCustomerInTheCase() {
        Transaction payment = payment("txn-1", "cust-1", "Corner Shop");
        caseSevenIsAboutPayment(payment);
        when(transactions.findTop20ByCustomerIdOrderByOccurredAtDesc("cust-1"))
                .thenReturn(List.of(payment));

        List<PastPayment> history = tool.customerHistory(7L);

        assertThat(history).containsExactly(new PastPayment(
                "txn-1", new BigDecimal("12.50"), "Corner Shop",
                Instant.parse("2026-12-27T10:00:00Z")));
    }

    // The agent must investigate the payment that opened the case, not guess from the history.
    @Test
    void givesThePaymentThatOpenedTheCase() {
        caseSevenIsAboutPayment(payment("txn-1", "cust-1", "Corner Shop"));

        PastPayment suspicious = tool.casePayment(7L);

        assertThat(suspicious).isEqualTo(new PastPayment(
                "txn-1", new BigDecimal("12.50"), "Corner Shop",
                Instant.parse("2026-12-27T10:00:00Z")));
    }

    @Test
    void failsWhenTheCaseDoesNotExist() {
        when(cases.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> tool.merchantDetails(99L))
                .isInstanceOf(CaseDoesNotExist.class);
    }

    @Test
    void failsWhenTheCaseHasNoPayment() {
        FraudCase fraudCase = new FraudCase();
        fraudCase.setTransactionId("txn-missing");
        when(cases.findById(7L)).thenReturn(Optional.of(fraudCase));
        when(transactions.findByTransactionId("txn-missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> tool.customerHistory(7L))
                .isInstanceOf(NoTransactionExist.class);
    }

    // Helper: "case number 7 is about this payment".
    private void caseSevenIsAboutPayment(Transaction payment) {
        FraudCase fraudCase = new FraudCase();
        fraudCase.setTransactionId(payment.getTransactionId());
        when(cases.findById(7L)).thenReturn(Optional.of(fraudCase));
        when(transactions.findByTransactionId(payment.getTransactionId()))
                .thenReturn(Optional.of(payment));
    }

    // Helper: build one payment with only the fields the tools read.
    private Transaction payment(String transactionId, String customerId, String merchantName) {
        Transaction payment = new Transaction();
        payment.setTransactionId(transactionId);
        payment.setCustomerId(customerId);
        payment.setMerchantName(merchantName);
        payment.setAmount(new BigDecimal("12.50"));
        payment.setOccurredAt(Instant.parse("2026-12-27T10:00:00Z"));
        return payment;
    }
}
