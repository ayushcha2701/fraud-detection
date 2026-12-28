package com.fraud_detection.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** version is the one the reviewer saw. If the case changed since then, the decision is refused. */
public record DecisionRequest(
        @NotNull Decision decision,
        @NotBlank @Size(max = 1000) String reason,
        @NotNull Long version) {

    /** APPROVED: the payment is genuine. REJECTED: the payment is fraud. */
    public enum Decision {
        APPROVED,
        REJECTED
    }
}
