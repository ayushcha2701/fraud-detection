package com.fraud_detection.jobs;

import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.fraud_detection.kafka.CaseOpened;
import com.fraud_detection.kafka.CaseOpenedPublisher;
import com.fraud_detection.repository.FraudCaseRepository;

/**
 * Tells the agent about cases it never heard of, for example because Kafka was down.
 * The agent may hear about a case twice. That is safe: only the first report is saved.
 */
@Component
public class AnnounceCasesJob {

    private static final Logger log = LoggerFactory.getLogger(AnnounceCasesJob.class);
    /** Younger cases are probably being announced right now. */
    private static final Duration WAIT = Duration.ofMinutes(1);

    private final FraudCaseRepository cases;
    private final CaseOpenedPublisher publisher;

    AnnounceCasesJob(FraudCaseRepository cases, CaseOpenedPublisher publisher) {
        this.cases = cases;
        this.publisher = publisher;
    }

    @Scheduled(initialDelayString = "${app.jobs.delay}", fixedDelayString = "${app.jobs.delay}")
    public void run() {
        var waiting = cases.findTop50ByAnnouncedAtIsNullAndCreatedAtBeforeOrderById(Instant.now().minus(WAIT));
        for (var fraudCase : waiting) {
            log.info("Announcing case {} again", fraudCase.getId());
            publisher.send(new CaseOpened(fraudCase.getId()));
        }
    }
}
