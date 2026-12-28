package com.fraud_detection.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class CaseOpenedPublisher {

    private static final Logger log = LoggerFactory.getLogger(CaseOpenedPublisher.class);
    private final KafkaTemplate<String, CaseOpened> kafka;
    private final String topic;

    CaseOpenedPublisher(KafkaTemplate<String, CaseOpened> kafka, @Value("${app.kafka.case-topic}") String topic) {
        this.kafka = kafka;
        this.topic = topic;
    }

    /** Runs after the commit, so the agent never hears about a case that is not saved yet. */
    @TransactionalEventListener
    public void send(CaseOpened event) {
        kafka.send(topic, String.valueOf(event.caseId()), event).whenComplete((sent, error) -> {
            if (error != null) {
                log.error("Case {} was not announced to the agent", event.caseId(), error);
            }
        });
    }
}
