package com.emrekiziltoprak.courier.outbox.autoconfigure;

import com.emrekiziltoprak.courier.outbox.OutboxEvent;
import com.emrekiziltoprak.courier.outbox.OutboxPublisher;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;


public class KafkaOutboxPublisher implements OutboxPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String topic;

    public KafkaOutboxPublisher(KafkaTemplate<String, String> kafkaTemplate,
                                String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Override
    public void publishOutboxEvent(OutboxEvent event) {
        try {
            kafkaTemplate.send(topic, event.aggregateId(), event.payload())
                    .get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Kafka send interrupted for event " + event.id(), e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Kafka send failed for event " + event.id(), e);
        }
    }
}

