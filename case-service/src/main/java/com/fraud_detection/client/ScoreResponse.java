package com.fraud_detection.client;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ScoreResponse(
        double score,
        boolean flagged,
        @JsonProperty("model_version") String modelVersion
) {
}
