package com.fraud_detection.jobs;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.fraud_detection.entity.FraudCase;
import com.fraud_detection.kafka.CaseOpened;
import com.fraud_detection.kafka.CaseOpenedPublisher;
import com.fraud_detection.repository.FraudCaseRepository;

class AnnounceCasesJobTest {

    private final FraudCaseRepository cases = mock(FraudCaseRepository.class);
    private final CaseOpenedPublisher publisher = mock(CaseOpenedPublisher.class);

    @Test
    void announcesEveryWaitingCaseAgain() {
        when(cases.findTop50ByAnnouncedAtIsNullAndCreatedAtBeforeOrderById(any()))
                .thenReturn(List.of(fraudCase(5L), fraudCase(6L)));

        new AnnounceCasesJob(cases, publisher).run();

        verify(publisher).send(new CaseOpened(5L));
        verify(publisher).send(new CaseOpened(6L));
    }

    private FraudCase fraudCase(Long id) {
        FraudCase fraudCase = new FraudCase();
        fraudCase.setId(id);
        return fraudCase;
    }
}
