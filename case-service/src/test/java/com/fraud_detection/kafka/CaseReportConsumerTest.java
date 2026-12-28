package com.fraud_detection.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;

import com.fraud_detection.dtos.CaseReportMessage;
import com.fraud_detection.entity.CaseReport;
import com.fraud_detection.entity.ReportStatus;
import com.fraud_detection.repository.CaseReportRepository;

class CaseReportConsumerTest {

    private final CaseReportRepository reports = mock(CaseReportRepository.class);
    private final CaseReportConsumer consumer = new CaseReportConsumer(reports);
    private final CaseReportMessage message = new CaseReportMessage(
            7L, ReportStatus.COMPLETED, "Too little history", "medium", List.of("txn-1"), "gemini", "v1");

    @Test
    void savesTheReport() {
        consumer.consume(message);

        ArgumentCaptor<CaseReport> saved = ArgumentCaptor.forClass(CaseReport.class);
        verify(reports).save(saved.capture());
        assertThat(saved.getValue().getCaseId()).isEqualTo(7L);
        assertThat(saved.getValue().getStatus()).isEqualTo(ReportStatus.COMPLETED);
        assertThat(saved.getValue().getSummary()).isEqualTo("Too little history");
        assertThat(saved.getValue().getRisk()).isEqualTo("medium");
        assertThat(saved.getValue().getSources()).containsExactly("txn-1");
        assertThat(saved.getValue().getModel()).isEqualTo("gemini");
        assertThat(saved.getValue().getPromptVersion()).isEqualTo("v1");
    }

    @Test
    void ignoresAReportThatWasAlreadySaved() {
        when(reports.existsByCaseId(7L)).thenReturn(true);

        consumer.consume(message);

        verify(reports, never()).save(any());
    }

    // For example a report for a case that does not exist: it must go to the dead-letter topic.
    @Test
    void doesNotHideARealDatabaseError() {
        when(reports.save(any())).thenThrow(new DataIntegrityViolationException("no such case"));

        assertThatThrownBy(() -> consumer.consume(message)).isInstanceOf(DataIntegrityViolationException.class);
    }
}
