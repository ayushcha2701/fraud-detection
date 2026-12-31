package com.fraud_detection.kafka;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import com.fraud_detection.repository.FraudCaseRepository;

@Component
public class CaseOpenedPublisher {

    private static final Logger log = LoggerFactory.getLogger(CaseOpenedPublisher.class);
    private final KafkaTemplate<String, CaseOpened> kafka;
    private final FraudCaseRepository cases;
    private final String topic;

    CaseOpenedPublisher(KafkaTemplate<String, CaseOpened> kafka, FraudCaseRepository cases,
            @Value("${app.kafka.case-topic}") String topic) {
        this.kafka = kafka;
        this.cases = cases;
        this.topic = topic;
    }

    /**
     * Runs after the commit, so the agent never hears about a case that is not saved yet.
     * If Kafka is down, announced_at stays empty and AnnounceCasesJob tries again.
     */
    @TransactionalEventListener
    public void send(CaseOpened event) {
        try {
            kafka.send(topic, String.valueOf(event.caseId()), event).whenComplete((sent, error) -> {
                if (error == null) {
                    cases.markAnnounced(event.caseId(), Instant.now());
                } else {
                    logFailure(event, error);
                }
            });
        } catch (RuntimeException error) {
            logFailure(event, error);
        }
    }

    private void logFailure(CaseOpened event, Throwable error) {
        log.error("Case {} was not announced to the agent, it will be tried again", event.caseId(), error);
    }
}
