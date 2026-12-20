package ru.dbocharov.course.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;
import ru.dbocharov.course.entity.OutboxEvent;

import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
public class OutboxKafkaPublisher {
    private final KafkaTemplate<String, String> kafkaTemplate;

    public CompletableFuture<SendResult<String, String>> publish(OutboxEvent event){
        return kafkaTemplate.send(
                event.getTopic(),
                event.getMessageKey(),
                event.getPayload()
        );
    }
}
