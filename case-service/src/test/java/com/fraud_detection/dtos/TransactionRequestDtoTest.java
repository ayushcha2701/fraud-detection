package com.fraud_detection.dtos;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class TransactionRequestDtoTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    private static final Instant PAST = Instant.parse("2026-01-01T10:00:00Z");

    @BeforeAll
    static void start() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void stop() {
        factory.close();
    }

    @Test
    void acceptsAGoodPayment() {
        assertThat(badFields("4242", "25.50", "INR", PAST)).isEmpty();
    }

    @Test
    void rejectsAFullCardNumber() {
        assertThat(badFields("4111111111111111", "25.50", "INR", PAST)).containsExactly("cardLast4");
    }

    @Test
    void rejectsZeroAndNegativeAmounts() {
        assertThat(badFields("4242", "0", "INR", PAST)).containsExactly("amount");
        assertThat(badFields("4242", "-5.00", "INR", PAST)).containsExactly("amount");
    }

    @Test
    void rejectsMoreThanTwoDecimals() {
        assertThat(badFields("4242", "25.505", "INR", PAST)).containsExactly("amount");
    }

    @Test
    void rejectsALowercaseCurrency() {
        assertThat(badFields("4242", "25.50", "inr", PAST)).containsExactly("currency");
    }

    @Test
    void rejectsATimeInTheFuture() {
        Instant tomorrow = Instant.now().plus(1, ChronoUnit.DAYS);
        assertThat(badFields("4242", "25.50", "INR", tomorrow)).containsExactly("occurredAt");
    }

    private List<String> badFields(String card, String amount, String currency, Instant time) {
        TransactionRequestDto dto = new TransactionRequestDto(
                "txn-1", "1234567890123456", card, "Corner Shop",
                new BigDecimal(amount), currency, 28.6, 77.2, time);
        return validator.validate(dto).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .toList();
    }
}
