package com.fraud_detection.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;

import com.fraud_detection.dtos.DecisionRequest;
import com.fraud_detection.dtos.DecisionRequest.Decision;
import com.fraud_detection.entity.CaseAudit;
import com.fraud_detection.entity.CaseReport;
import com.fraud_detection.entity.CaseStatus;
import com.fraud_detection.entity.FraudCase;
import com.fraud_detection.entity.Transaction;
import com.fraud_detection.exception.CaseCannotBeDecided;
import com.fraud_detection.exception.CaseDoesNotExist;
import com.fraud_detection.repository.CaseAuditRepository;
import com.fraud_detection.repository.CaseReportRepository;
import com.fraud_detection.repository.FraudCaseRepository;
import com.fraud_detection.repository.TransactionRepository;
import com.fraud_detection.service.CaseReviewService.Reviewer;

class CaseReviewServiceTest {

    private static final Reviewer ANALYST = new Reviewer("id-asha", "asha", false);
    private static final Reviewer SUPERVISOR = new Reviewer("id-sam", "sam", true);

    private final FraudCaseRepository cases = mock(FraudCaseRepository.class);
    private final TransactionRepository transactions = mock(TransactionRepository.class);
    private final CaseReportRepository reports = mock(CaseReportRepository.class);
    private final CaseAuditRepository audit = mock(CaseAuditRepository.class);
    private final CaseReviewService service =
            new CaseReviewService(cases, transactions, reports, audit, new BigDecimal("1000"));

    private final FraudCase fraudCase = new FraudCase();
    private final Transaction payment = new Transaction();

    @BeforeEach
    void openCaseSeven() {
        fraudCase.setId(7L);
        fraudCase.setTransactionId("txn-1");
        fraudCase.setStatus(CaseStatus.OPEN);
        fraudCase.setModelVersion("xgb-1");
        fraudCase.setVersion(0L);
        payment.setTransactionId("txn-1");
        payment.setAmount(new BigDecimal("999.99"));
        when(cases.findById(7L)).thenReturn(Optional.of(fraudCase));
        when(transactions.findByTransactionId("txn-1")).thenReturn(Optional.of(payment));
    }

    @Test
    void savesTheDecisionAndWritesWhoDidWhatAndWhy() {
        CaseReport report = new CaseReport();
        report.setModel("gemini");
        report.setPromptVersion("v1");
        when(reports.findByCaseId(7L)).thenReturn(Optional.of(report));

        service.decide(7L, new DecisionRequest(Decision.REJECTED, "Customer denies it", 0L), ANALYST);

        assertThat(fraudCase.getStatus()).isEqualTo(CaseStatus.REJECTED);
        verify(cases).save(fraudCase);
        ArgumentCaptor<CaseAudit> saved = ArgumentCaptor.forClass(CaseAudit.class);
        verify(audit).save(saved.capture());
        CaseAudit entry = saved.getValue();
        assertThat(entry.getCaseId()).isEqualTo(7L);
        assertThat(entry.getActorId()).isEqualTo("id-asha");
        assertThat(entry.getActorName()).isEqualTo("asha");
        assertThat(entry.getStatusBefore()).isEqualTo(CaseStatus.OPEN);
        assertThat(entry.getStatusAfter()).isEqualTo(CaseStatus.REJECTED);
        assertThat(entry.getReason()).isEqualTo("Customer denies it");
        assertThat(entry.getModelVersion()).isEqualTo("xgb-1");
        assertThat(entry.getAgentModel()).isEqualTo("gemini");
        assertThat(entry.getPromptVersion()).isEqualTo("v1");
    }

    @Test
    void aHighValueCaseNeedsASupervisor() {
        payment.setAmount(new BigDecimal("1000.00"));

        assertThatThrownBy(() -> service.decide(7L, approve(0L), ANALYST))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(fraudCase.getStatus()).isEqualTo(CaseStatus.OPEN);
        verifyNoInteractions(audit);

        service.decide(7L, approve(0L), SUPERVISOR);
        assertThat(fraudCase.getStatus()).isEqualTo(CaseStatus.APPROVED);
    }

    @Test
    void aCaseIsDecidedOnlyOnce() {
        fraudCase.setStatus(CaseStatus.APPROVED);

        assertThatThrownBy(() -> service.decide(7L, approve(0L), SUPERVISOR))
                .isInstanceOf(CaseCannotBeDecided.class);
        verifyNoInteractions(audit);
    }

    @Test
    void refusesADecisionBasedOnAnOldView() {
        fraudCase.setVersion(1L);

        assertThatThrownBy(() -> service.decide(7L, approve(0L), ANALYST))
                .isInstanceOf(CaseCannotBeDecided.class);
        verifyNoInteractions(audit);
    }

    @Test
    void anUnknownCaseIsAnError() {
        when(cases.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.view(99L)).isInstanceOf(CaseDoesNotExist.class);
    }

    private DecisionRequest approve(Long version) {
        return new DecisionRequest(Decision.APPROVED, "Customer confirmed", version);
    }
}
