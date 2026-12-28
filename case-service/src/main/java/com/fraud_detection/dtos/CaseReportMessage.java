package com.fraud_detection.dtos;

import java.util.List;

import com.fraud_detection.entity.ReportStatus;

public record CaseReportMessage(
        Long caseId,
        ReportStatus status,
        String summary,
        String risk,
        List<String> sources,
        String model,
        String promptVersion) {
}
