package ru.dbocharov.course.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.KafkaException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.course.entity.OutboxEvent;
import ru.dbocharov.course.repository.OutboxEventRepository;

import java.time.Instant;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxDispatcher {
    private final OutboxEventRepository outboxEventRepository;
    private final OutboxKafkaPublisher publisher;

    private final static long TIMEOUT_SECONDS = 12L;

    @Transactional
    public void dispatchNext(){
        var pending = outboxEventRepository.findNextPending(Instant.now());

        if (pending.isEmpty()) return;

        OutboxEvent event = pending.get();

        try {
            publisher.publish(event).get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            event.markPublished(Instant.now());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Отправка outbox прервана", e);
        } catch (ExecutionException e) {
            event.scheduleRetry(Instant.now(), e.getMessage());
            log.warn("Не удалось отправить событие {}", event.getEventId(), e);
        } catch (KafkaException | org.springframework.kafka.KafkaException e){
            event.scheduleRetry(Instant.now(), e.getMessage());
            log.warn("Не удалось отправить событие {}", event.getEventId(), e);
        }
        catch (TimeoutException e) {
            event.scheduleRetry(Instant.now(), e.getMessage());
            log.warn("Не удалось отправить событие {}", event.getEventId(), e);
        }
    }
}
