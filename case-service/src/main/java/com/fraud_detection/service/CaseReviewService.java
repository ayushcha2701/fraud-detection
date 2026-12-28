package com.fraud_detection.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fraud_detection.dtos.CaseSummary;
import com.fraud_detection.dtos.CaseView;
import com.fraud_detection.dtos.DecisionRequest;
import com.fraud_detection.entity.CaseAudit;
import com.fraud_detection.entity.CaseReport;
import com.fraud_detection.entity.CaseStatus;
import com.fraud_detection.entity.FraudCase;
import com.fraud_detection.entity.Transaction;
import com.fraud_detection.exception.CaseCannotBeDecided;
import com.fraud_detection.exception.CaseDoesNotExist;
import com.fraud_detection.exception.NoTransactionExist;
import com.fraud_detection.repository.CaseAuditRepository;
import com.fraud_detection.repository.CaseReportRepository;
import com.fraud_detection.repository.FraudCaseRepository;
import com.fraud_detection.repository.TransactionRepository;

@Service
public class CaseReviewService {

    /** The person who decides. The values come from the token, never from the request body. */
    public record Reviewer(String id, String name, boolean supervisor) {
    }

    private final FraudCaseRepository cases;
    private final TransactionRepository transactions;
    private final CaseReportRepository reports;
    private final CaseAuditRepository audit;
    private final BigDecimal supervisorFrom;

    CaseReviewService(FraudCaseRepository cases, TransactionRepository transactions, CaseReportRepository reports,
            CaseAuditRepository audit, @Value("${app.review.supervisor-from}") BigDecimal supervisorFrom) {
        this.cases = cases;
        this.transactions = transactions;
        this.reports = reports;
        this.audit = audit;
        this.supervisorFrom = supervisorFrom;
    }

    @Transactional(readOnly = true)
    public List<CaseSummary> openCases() {
        return cases.findTop50ByStatusOrderByRiskScoreDesc(CaseStatus.OPEN).stream().map(CaseSummary::of).toList();
    }

    @Transactional(readOnly = true)
    public CaseView view(Long caseId) {
        FraudCase fraudCase = findCase(caseId);
        return CaseView.of(fraudCase, findPayment(fraudCase), reports.findByCaseId(caseId).orElse(null));
    }

    /** Changes the case and writes the audit row in one transaction: both happen, or neither. */
    @Transactional
    public void decide(Long caseId, DecisionRequest request, Reviewer reviewer) {
        FraudCase fraudCase = findCase(caseId);

        if (findPayment(fraudCase).getAmount().compareTo(supervisorFrom) >= 0 && !reviewer.supervisor()) {
            throw new AccessDeniedException("A high-value case needs a supervisor");
        }
        if (fraudCase.getStatus() != CaseStatus.OPEN) {
            throw new CaseCannotBeDecided("Case " + caseId + " is already decided");
        }
        if (!request.version().equals(fraudCase.getVersion())) {
            throw new CaseCannotBeDecided("Case " + caseId + " changed since you opened it");
        }

        CaseReport report = reports.findByCaseId(caseId).orElse(null);
        CaseStatus before = fraudCase.getStatus();
        fraudCase.setStatus(CaseStatus.valueOf(request.decision().name()));
        cases.save(fraudCase);

        CaseAudit entry = new CaseAudit();
        entry.setCaseId(caseId);
        entry.setActorId(reviewer.id());
        entry.setActorName(reviewer.name());
        entry.setStatusBefore(before);
        entry.setStatusAfter(fraudCase.getStatus());
        entry.setReason(request.reason());
        entry.setModelVersion(fraudCase.getModelVersion());
        entry.setAgentModel(report == null ? null : report.getModel());
        entry.setPromptVersion(report == null ? null : report.getPromptVersion());
        audit.save(entry);
    }

    private FraudCase findCase(Long caseId) {
        return cases.findById(caseId).orElseThrow(() -> new CaseDoesNotExist("There is no case " + caseId));
    }

    private Transaction findPayment(FraudCase fraudCase) {
        return transactions.findByTransactionId(fraudCase.getTransactionId())
                .orElseThrow(() -> new NoTransactionExist("Case " + fraudCase.getId() + " has no payment"));
    }
}
