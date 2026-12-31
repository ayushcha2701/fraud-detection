package com.fraud_detection.kafka;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;

import com.fraud_detection.repository.FraudCaseRepository;

@SuppressWarnings("unchecked")
class CaseOpenedPublisherTest {

    private final KafkaTemplate<String, CaseOpened> kafka = mock(KafkaTemplate.class);
    private final FraudCaseRepository cases = mock(FraudCaseRepository.class);
    private final CaseOpenedPublisher publisher = new CaseOpenedPublisher(kafka, cases, "cases-opened");
    private final CaseOpened event = new CaseOpened(7L);

    @Test
    void remembersThatTheAgentWasTold() {
        when(kafka.send("cases-opened", "7", event)).thenReturn(CompletableFuture.completedFuture(null));

        publisher.send(event);

        verify(cases).markAnnounced(eq(7L), any());
    }

    @Test
    void theCaseKeepsWaitingWhenKafkaRefuses() {
        when(kafka.send("cases-opened", "7", event))
                .thenReturn(CompletableFuture.failedFuture(new KafkaException("down")));

        publisher.send(event);

        verifyNoInteractions(cases);
    }

    @Test
    void theCaseKeepsWaitingWhenKafkaIsDown() {
        when(kafka.send("cases-opened", "7", event)).thenThrow(new KafkaException("down"));

        assertThatCode(() -> publisher.send(event)).doesNotThrowAnyException();
        verifyNoInteractions(cases);
    }
}
