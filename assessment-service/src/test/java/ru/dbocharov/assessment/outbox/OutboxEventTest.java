package ru.dbocharov.assessment.outbox;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.dbocharov.assessment.entity.OutboxEvent;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxEventTest {
    @Test
    @DisplayName("Задержка повторов растёт до минуты и больше не увеличивается")
    void retryDelayGrowsAndStopsAtOneMinute() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        OutboxEvent event = new OutboxEvent(UUID.randomUUID(), "topic", "key", "{}", now);
        int[] delays = {2, 4, 8, 16, 32, 60, 60, 60};
        for (int index = 0; index < delays.length; index++) {
            event.scheduleRetry(now, "Unavailable");
            assertThat(event.getAttempts()).isEqualTo(index + 1);
            assertThat(event.getNextAttemptAt()).isEqualTo(now.plusSeconds(delays[index]));
            assertThat(event.getPublishedAt()).isNull();
        }
    }

    @Test
    @DisplayName("Длинная ошибка обрезается, а отсутствующая получает описание")
    void retryErrorFitsDatabaseColumnAndHandlesNull() {
        OutboxEvent event = new OutboxEvent(UUID.randomUUID(), "topic", "key", "{}", Instant.now());
        event.scheduleRetry(Instant.now(), "x".repeat(1500));
        assertThat(event.getLastError()).isEqualTo("x".repeat(1000));
        event.scheduleRetry(Instant.now(), null);
        assertThat(event.getLastError()).isNotBlank();
    }
}
