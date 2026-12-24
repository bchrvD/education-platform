package ru.dbocharov.assessment.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OutboxScheduler {
    private final OutboxKafkaDispatcher dispatcher;

    @Scheduled(fixedDelayString = "${outbox.poll-delay-ms:1000}")
    public void dispatch(){
        dispatcher.dispatchNext();
    }
}
