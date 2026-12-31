package ru.dbocharov.assessment;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaAdmin;
import org.testcontainers.kafka.KafkaContainer;
import ru.dbocharov.assessment.entity.OutboxEvent;
import ru.dbocharov.assessment.outbox.OutboxKafkaDispatcher;
import ru.dbocharov.assessment.outbox.OutboxKafkaPublisher;
import ru.dbocharov.assessment.repository.OutboxEventRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Import({OutboxKafkaDispatcher.class, OutboxKafkaPublisher.class, OutboxKafkaIT.KafkaInfrastructure.class})
class OutboxKafkaIT extends BaseIT {
    private static final String ASSIGNMENT_TOPIC = "education.assignment.v1";
    private static final String GRADE_TOPIC = "education.grade.v1";

    @Autowired OutboxKafkaDispatcher dispatcher;
    @Autowired OutboxEventRepository events;
    @Autowired KafkaContainer kafka;

    @TestConfiguration(proxyBeanMethods = false)
    static class KafkaInfrastructure {
        @Bean
        @ServiceConnection
        KafkaContainer kafka() {
            return new KafkaContainer("apache/kafka:4.1.1");
        }

        @Bean
        KafkaAdmin.NewTopics outboxTopics() {
            return new KafkaAdmin.NewTopics(new NewTopic(ASSIGNMENT_TOPIC, 1, (short) 1),
                    new NewTopic(GRADE_TOPIC, 1, (short) 1));
        }
    }

    @ParameterizedTest(name = "{displayName}: {0}")
    @ValueSource(strings = {ASSIGNMENT_TOPIC, GRADE_TOPIC})
    @DisplayName("Outbox доставляет событие в Kafka с исходными ключом и JSON")
    void eventReachesRealKafkaAndIsMarkedPublished(String topic) {
        UUID aggregateId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        String type = topic.equals(ASSIGNMENT_TOPIC) ? "AssignmentPublished" : "GradeChanged";
        String payload = json.writeValueAsString(Map.of("eventId", eventId, "type", type,
                "schemaVersion", 1, "aggregateId", aggregateId, "aggregateVersion", 1,
                "payload", Map.of("points", 18, "maxPoints", 20)));
        OutboxEvent event = new OutboxEvent(eventId, topic, aggregateId.toString(), payload, Instant.now().minusSeconds(1));
        try (var consumer = consumer()) {
            var partition = new TopicPartition(topic, 0);
            consumer.assign(List.of(partition));
            consumer.seekToEnd(List.of(partition));
            consumer.position(partition, Duration.ofSeconds(10));
            events.save(event);
            dispatcher.dispatchNext();
            ConsumerRecord<String, String> delivered = null;
            long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
            while (delivered == null && System.nanoTime() < deadline) {
                for (var record : consumer.poll(Duration.ofSeconds(1))) {
                    if (aggregateId.toString().equals(record.key())) delivered = record;
                }
            }
            assertThat(delivered).as("Событие должно быть прочитано из Kafka").isNotNull();
            assertThat(delivered.topic()).isEqualTo(topic);
            assertThat(delivered.key()).isEqualTo(aggregateId.toString());
            // JSONB may reorder object keys, so compare structured payloads.
            assertThat(json.readTree(delivered.value())).isEqualTo(json.readTree(payload));
            var stored = events.findById(eventId).orElseThrow();
            assertThat(stored.getPublishedAt()).isNotNull();
            assertThat(stored.getLastError()).isNull();
            assertThat(stored.getAttempts()).isZero();
        }
    }

    private KafkaConsumer<String, String> consumer() {
        return new KafkaConsumer<>(Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "outbox-it-" + UUID.randomUUID(),
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false,
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class));
    }
}
