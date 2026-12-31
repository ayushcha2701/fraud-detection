package com.fraud_detection.jobs;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.fraud_detection.client.ScoringClient;
import com.fraud_detection.entity.ScoreStatus;
import com.fraud_detection.entity.Transaction;
import com.fraud_detection.repository.TransactionRepository;
import com.fraud_detection.service.TransactionRecorder;

/** Scores payments that arrived while the model service was down, and opens a case if needed. */
@Component
public class ScorePaymentsJob {

    private static final Logger log = LoggerFactory.getLogger(ScorePaymentsJob.class);

    private final TransactionRepository transactions;
    private final ScoringClient scoringClient;
    private final TransactionRecorder recorder;

    ScorePaymentsJob(TransactionRepository transactions, ScoringClient scoringClient, TransactionRecorder recorder) {
        this.transactions = transactions;
        this.scoringClient = scoringClient;
        this.recorder = recorder;
    }

    @Scheduled(initialDelayString = "${app.jobs.delay}", fixedDelayString = "${app.jobs.delay}")
    public void run() {
        for (var payment : transactions.findTop50ByScoreStatusOrderById(ScoreStatus.PENDING_SCORE)) {
            try {
                score(payment);
            } catch (RuntimeException e) {
                // one bad payment must not stop the others
                log.error("Payment {} could not be scored", payment.getTransactionId(), e);
            }
        }
    }

    private void score(Transaction payment) {
        scoringClient.score(payment.getAmount(), payment.getOccurredAt()).ifPresent(score -> {
            payment.setRiskScore(score.score());
            payment.setFlagged(score.flagged());
            payment.setModelVersion(score.modelVersion());
            payment.setScoreStatus(ScoreStatus.SCORED);
            recorder.record(payment);
            log.info("Payment {} scored later, flagged: {}", payment.getTransactionId(), score.flagged());
        });
    }
}
