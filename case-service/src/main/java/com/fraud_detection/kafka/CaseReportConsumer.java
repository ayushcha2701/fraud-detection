package com.fraud_detection.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.fraud_detection.dtos.CaseReportMessage;
import com.fraud_detection.entity.CaseReport;
import com.fraud_detection.repository.CaseReportRepository;

@Component
public class CaseReportConsumer {

    private static final Logger log = LoggerFactory.getLogger(CaseReportConsumer.class);
    private final CaseReportRepository reports;

    CaseReportConsumer(CaseReportRepository reports) {
        this.reports = reports;
    }

    @KafkaListener(topics = "${app.kafka.report-topic}", properties = {
            "spring.json.value.default.type=com.fraud_detection.dtos.CaseReportMessage",
            "spring.json.use.type.headers=false" })
    public void consume(CaseReportMessage message) {
        if (reports.existsByCaseId(message.caseId())) {
            return;
        }

        CaseReport report = new CaseReport();
        report.setCaseId(message.caseId());
        report.setStatus(message.status());
        report.setSummary(message.summary());
        report.setRisk(message.risk());
        report.setSources(message.sources());
        report.setModel(message.model());
        report.setPromptVersion(message.promptVersion());

        try {
            reports.save(report);
        } catch (DataIntegrityViolationException ex) {
            if (reports.existsByCaseId(message.caseId())) {
                return;
            }
            throw ex;
        }
        log.info("Report saved for case {}: {}", message.caseId(), message.status());
    }
}
