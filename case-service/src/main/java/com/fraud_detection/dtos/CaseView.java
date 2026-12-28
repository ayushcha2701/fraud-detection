package com.fraud_detection.dtos;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.fraud_detection.entity.CaseReport;
import com.fraud_detection.entity.CaseStatus;
import com.fraud_detection.entity.FraudCase;
import com.fraud_detection.entity.ReportStatus;
import com.fraud_detection.entity.Transaction;

/** What a reviewer sees. report is null until the agent has finished. */
public record CaseView(
        Long id,
        Long version,
        CaseStatus status,
        Double riskScore,
        String transactionId,
        String customerId,
        String cardLast4,
        String merchantName,
        BigDecimal amount,
        String currency,
        Instant occurredAt,
        Report report) {

    public record Report(ReportStatus status, String summary, String risk, List<String> sources) {
    }

    public static CaseView of(FraudCase fraudCase, Transaction payment, CaseReport report) {
        return new CaseView(fraudCase.getId(), fraudCase.getVersion(), fraudCase.getStatus(),
                fraudCase.getRiskScore(), payment.getTransactionId(), payment.getCustomerId(),
                payment.getCardLast4(), payment.getMerchantName(), payment.getAmount(), payment.getCurrency(),
                payment.getOccurredAt(),
                report == null ? null : new Report(report.getStatus(), report.getSummary(), report.getRisk(),
                        report.getSources()));
    }
}
