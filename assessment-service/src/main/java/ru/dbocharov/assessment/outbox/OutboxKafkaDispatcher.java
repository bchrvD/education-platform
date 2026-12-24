package ru.dbocharov.assessment.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.KafkaException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.assessment.entity.OutboxEvent;
import ru.dbocharov.assessment.repository.OutboxEventRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxKafkaDispatcher {
    private final static long TIMEOUT_SECONDS = 12L;

    private final OutboxEventRepository outboxEventRepository;
    private final OutboxKafkaPublisher outboxKafkaPublisher;

    @Transactional
    public void dispatchNext() {
        Optional<OutboxEvent> optionalEvent = outboxEventRepository.findNextPending(Instant.now());
        if (optionalEvent.isEmpty()) return;
        OutboxEvent event = optionalEvent.get();
        try {
            outboxKafkaPublisher.publish(event).get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            event.markPublished(Instant.now());
            outboxEventRepository.save(event);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Отправка outbox прервана", e);
        } catch (ExecutionException e) {
            event.scheduleRetry(Instant.now(), e.getMessage());
            log.warn("Не удалось отправить событие {}", event.getEventId(), e);
        } catch (KafkaException | org.springframework.kafka.KafkaException e) {
            event.scheduleRetry(Instant.now(), e.getMessage());
            log.warn("Не удалось отправить событие {}", event.getEventId(), e);
        } catch (TimeoutException e) {
            event.scheduleRetry(Instant.now(), e.getMessage());
            log.warn("Не удалось отправить событие {}", event.getEventId(), e);
        }
    }
}
