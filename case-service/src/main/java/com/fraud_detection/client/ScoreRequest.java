package com.fraud_detection.client;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ScoreRequest(
        BigDecimal amt,
        @JsonProperty("trans_date_trans_time") String transDateTransTime
) {
}
