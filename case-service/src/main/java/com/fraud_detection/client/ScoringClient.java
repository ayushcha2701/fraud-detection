package com.fraud_detection.client;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class ScoringClient {

    private static final Logger log = LoggerFactory.getLogger(ScoringClient.class);
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneOffset.UTC);

    private final RestClient restClient;

    public ScoringClient(@Value("${scoring.service.url}") String baseUrl) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(2));
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    public Optional<ScoreResponse> score(BigDecimal amount, Instant occurredAt) {
        try {
            var request = new ScoreRequest(amount, TIME.format(occurredAt));
            return Optional.ofNullable(restClient.post()
                    .uri("/score")
                    .body(request)
                    .retrieve()
                    .body(ScoreResponse.class));
        } catch (RestClientException e) {
            log.warn("scoring failed: {}", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }
}
