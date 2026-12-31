package ru.dbocharov.assessment.outbox;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.SendResult;
import ru.dbocharov.assessment.entity.OutboxEvent;
import ru.dbocharov.assessment.repository.OutboxEventRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxKafkaDispatcherTest {
    @Mock OutboxEventRepository events;
    @Mock OutboxKafkaPublisher publisher;
    @Mock CompletableFuture<SendResult<String, String>> confirmation;
    OutboxKafkaDispatcher dispatcher;
    OutboxEvent event;

    @BeforeEach
    void setUp() {
        dispatcher = new OutboxKafkaDispatcher(events, publisher);
        event = new OutboxEvent(UUID.randomUUID(), "education.grade.v1", UUID.randomUUID().toString(), "{}", Instant.now());
    }

    @Test
    @DisplayName("Пустой outbox не вызывает отправку в Kafka")
    void noPendingEventDoesNotPublish() {
        when(events.findNextPending(any())).thenReturn(Optional.empty());
        dispatcher.dispatchNext();
        verifyNoInteractions(publisher);
        verify(events, never()).save(any());
    }

    @Test
    @DisplayName("Событие отмечается отправленным только после подтверждения Kafka")
    void successfulConfirmationMarksEventPublished() throws Exception {
        prepareEvent();
        event.scheduleRetry(Instant.now(), "Previous failure");
        when(publisher.publish(event)).thenReturn(confirmation);
        Instant before = Instant.now();
        dispatcher.dispatchNext();
        assertThat(event.getPublishedAt()).isBetween(before, Instant.now());
        assertThat(event.getLastError()).isNull();
        assertThat(event.getAttempts()).isEqualTo(1);
        var order = inOrder(publisher, confirmation, events);
        order.verify(publisher).publish(event);
        order.verify(confirmation).get(12, TimeUnit.SECONDS);
        order.verify(events).save(event);
    }

    @ParameterizedTest(name = "{displayName}: {0}")
    @ValueSource(strings = {"ошибка подтверждения", "таймаут"})
    @DisplayName("Неуспешное подтверждение планирует повтор без отметки публикации")
    void failedConfirmationSchedulesRetry(String failure) throws Exception {
        prepareEvent();
        when(publisher.publish(event)).thenReturn(confirmation);
        Exception exception = failure.equals("таймаут") ? new TimeoutException("Timed out")
                : new ExecutionException(new IllegalStateException("Unavailable"));
        when(confirmation.get(12, TimeUnit.SECONDS)).thenThrow(exception);
        Instant before = Instant.now();
        dispatcher.dispatchNext();
        assertRetryScheduled(before);
    }

    @ParameterizedTest(name = "{displayName}: {0}")
    @ValueSource(strings = {"Kafka", "Spring Kafka"})
    @DisplayName("Ошибка непосредственно при отправке тоже планирует повтор")
    void synchronousSendFailureSchedulesRetry(String failure) {
        prepareEvent();
        RuntimeException exception = failure.equals("Kafka") ? new org.apache.kafka.common.KafkaException("Unavailable")
                : new org.springframework.kafka.KafkaException("Unavailable");
        when(publisher.publish(event)).thenThrow(exception);
        Instant before = Instant.now();
        dispatcher.dispatchNext();
        assertRetryScheduled(before);
    }

    @Test
    @DisplayName("Прерывание ожидания сохраняет флаг прерывания потока")
    void interruptedConfirmationRestoresInterruptFlag() throws Exception {
        prepareEvent();
        when(publisher.publish(event)).thenReturn(confirmation);
        when(confirmation.get(12, TimeUnit.SECONDS)).thenThrow(new InterruptedException("Interrupted"));
        try {
            assertThatThrownBy(dispatcher::dispatchNext).isInstanceOf(IllegalStateException.class)
                    .hasCauseInstanceOf(InterruptedException.class);
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
            assertThat(event.getPublishedAt()).isNull();
            assertThat(event.getAttempts()).isZero();
            verify(events, never()).save(any());
        } finally {
            Thread.interrupted();
        }
    }

    private void prepareEvent() {
        when(events.findNextPending(any())).thenReturn(Optional.of(event));
    }

    private void assertRetryScheduled(Instant before) {
        assertThat(event.getPublishedAt()).isNull();
        assertThat(event.getAttempts()).isEqualTo(1);
        assertThat(event.getLastError()).isNotBlank();
        assertThat(event.getNextAttemptAt()).isBetween(before.plusSeconds(2), Instant.now().plusSeconds(2));
    }
}
