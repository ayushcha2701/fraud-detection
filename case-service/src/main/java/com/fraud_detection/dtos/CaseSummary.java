package com.fraud_detection.dtos;

import java.time.Instant;

import com.fraud_detection.entity.CaseStatus;
import com.fraud_detection.entity.FraudCase;

public record CaseSummary(Long id, String transactionId, CaseStatus status, Double riskScore, Instant createdAt) {

    public static CaseSummary of(FraudCase fraudCase) {
        return new CaseSummary(fraudCase.getId(), fraudCase.getTransactionId(), fraudCase.getStatus(),
                fraudCase.getRiskScore(), fraudCase.getCreatedAt());
    }
}
