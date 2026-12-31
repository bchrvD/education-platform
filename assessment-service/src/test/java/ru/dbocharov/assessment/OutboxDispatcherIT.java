package ru.dbocharov.assessment;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ru.dbocharov.assessment.entity.OutboxEvent;
import ru.dbocharov.assessment.outbox.OutboxKafkaDispatcher;
import ru.dbocharov.assessment.outbox.OutboxKafkaPublisher;
import ru.dbocharov.assessment.repository.OutboxEventRepository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@Import(OutboxKafkaDispatcher.class)
class OutboxDispatcherIT extends BaseIT {
    @Autowired OutboxKafkaDispatcher dispatcher;
    @Autowired OutboxEventRepository events;
    @MockitoBean OutboxKafkaPublisher publisher;

    @Test
    @DisplayName("Подтверждённая отправка сохраняет publishedAt и исключает повтор")
    void confirmedEventIsPersistedAndNotSelectedAgain() {
        OutboxEvent event = pending(UUID.randomUUID(), Instant.now().minusSeconds(10));
        events.save(event);
        when(publisher.publish(any())).thenReturn(CompletableFuture.completedFuture(null));
        dispatcher.dispatchNext();
        dispatcher.dispatchNext();
        var stored = events.findById(event.getEventId()).orElseThrow();
        assertThat(stored.getPublishedAt()).isNotNull();
        assertThat(stored.getLastError()).isNull();
        assertThat(stored.getAttempts()).isZero();
        verify(publisher, times(1)).publish(argThat(value -> value.getEventId().equals(event.getEventId())));
    }

    @Test
    @DisplayName("Ошибка отправки сохраняет повтор в БД, успешный повтор очищает ошибку")
    void failedSendPersistsRetryAndLaterSuccessClearsError() {
        OutboxEvent event = pending(UUID.randomUUID(), Instant.now().minusSeconds(10));
        events.save(event);
        when(publisher.publish(any())).thenReturn(CompletableFuture.failedFuture(new IllegalStateException("Kafka unavailable")));
        Instant before = Instant.now();
        dispatcher.dispatchNext();
        var failed = events.findById(event.getEventId()).orElseThrow();
        assertThat(failed.getPublishedAt()).isNull();
        assertThat(failed.getAttempts()).isEqualTo(1);
        assertThat(failed.getLastError()).contains("Kafka unavailable");
        assertThat(failed.getNextAttemptAt()).isAfter(before.plusSeconds(1));
        // Make the scheduled time deterministic; the dispatcher must skip it without sleeping.
        db.update("UPDATE outbox_events SET next_attempt_at=? WHERE event_id=?",
                Timestamp.from(Instant.now().plusSeconds(3600)), event.getEventId());
        dispatcher.dispatchNext();
        verify(publisher, times(1)).publish(any());
        db.update("UPDATE outbox_events SET next_attempt_at=? WHERE event_id=?",
                Timestamp.from(Instant.now().minusSeconds(1)), event.getEventId());
        when(publisher.publish(any())).thenReturn(CompletableFuture.completedFuture(null));
        dispatcher.dispatchNext();
        var delivered = events.findById(event.getEventId()).orElseThrow();
        assertThat(delivered.getPublishedAt()).isNotNull();
        assertThat(delivered.getAttempts()).isEqualTo(1);
        assertThat(delivered.getLastError()).isNull();
        verify(publisher, times(2)).publish(any());
    }

    @Test
    @DisplayName("Выборка пропускает опубликованные события и будущие повторы")
    void selectionSkipsPublishedAndNotYetDueEvents() {
        Instant past = Instant.now().minusSeconds(60);
        OutboxEvent published = pending(UUID.randomUUID(), past);
        published.markPublished(past);
        OutboxEvent future = pending(UUID.randomUUID(), past);
        future.scheduleRetry(Instant.now().plusSeconds(3600), "Later");
        OutboxEvent ready = pending(UUID.randomUUID(), past);
        events.save(published);
        events.save(future);
        events.save(ready);
        when(publisher.publish(any())).thenReturn(CompletableFuture.completedFuture(null));
        dispatcher.dispatchNext();
        verify(publisher).publish(argThat(value -> value.getEventId().equals(ready.getEventId())));
        assertThat(events.findById(future.getEventId()).orElseThrow().getPublishedAt()).isNull();
    }

    @Test
    @DisplayName("Очередь обрабатывает готовые события по времени и eventId")
    void pendingEventsFollowStableQueueOrder() {
        Instant past = Instant.now().minusSeconds(60);
        UUID firstId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID secondId = UUID.fromString("00000000-0000-0000-0000-000000000002");
        OutboxEvent later = pending(UUID.randomUUID(), past.plusSeconds(1));
        events.save(later);
        events.save(pending(secondId, past));
        events.save(pending(firstId, past));
        when(publisher.publish(any())).thenReturn(CompletableFuture.completedFuture(null));
        dispatcher.dispatchNext();
        dispatcher.dispatchNext();
        dispatcher.dispatchNext();
        var order = inOrder(publisher);
        order.verify(publisher).publish(argThat(value -> value.getEventId().equals(firstId)));
        order.verify(publisher).publish(argThat(value -> value.getEventId().equals(secondId)));
        order.verify(publisher).publish(argThat(value -> value.getEventId().equals(later.getEventId())));
    }

    private OutboxEvent pending(UUID id, Instant createdAt) {
        return new OutboxEvent(id, "education.grade.v1", UUID.randomUUID().toString(), "{}", createdAt);
    }
}
