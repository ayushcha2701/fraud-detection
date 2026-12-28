package com.fraud_detection.controller;

import java.util.List;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.fraud_detection.dtos.CaseSummary;
import com.fraud_detection.dtos.CaseView;
import com.fraud_detection.dtos.DecisionRequest;
import com.fraud_detection.exception.CaseCannotBeDecided;
import com.fraud_detection.exception.CaseDoesNotExist;
import com.fraud_detection.service.CaseReviewService;
import com.fraud_detection.service.CaseReviewService.Reviewer;

import jakarta.validation.Valid;

@RestController
@RequestMapping("cases")
public class CaseController {

    private final CaseReviewService review;

    CaseController(CaseReviewService review) {
        this.review = review;
    }

    @GetMapping
    public List<CaseSummary> openCases() {
        return review.openCases();
    }

    @GetMapping("/{caseId}")
    public CaseView view(@PathVariable Long caseId) {
        return review.view(caseId);
    }

    @PostMapping("/{caseId}/decision")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decide(@PathVariable Long caseId, @RequestBody @Valid DecisionRequest request,
            @AuthenticationPrincipal Jwt token, Authentication login) {
        String name = token.getClaimAsString("preferred_username");
        boolean supervisor = login.getAuthorities().stream()
                .anyMatch(role -> "ROLE_SUPERVISOR".equals(role.getAuthority()));
        review.decide(caseId, request,
                new Reviewer(token.getSubject(), name == null ? token.getSubject() : name, supervisor));
    }

    @ExceptionHandler(CaseDoesNotExist.class)
    ProblemDetail notFound(CaseDoesNotExist ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(CaseCannotBeDecided.class)
    ProblemDetail conflict(CaseCannotBeDecided ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail decidedByAnother(OptimisticLockingFailureException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Someone else just decided this case");
    }
}
