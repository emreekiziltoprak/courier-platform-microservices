package com.emrekiziltoprak.courier.outbox.autoconfigure;

import com.emrekiziltoprak.courier.outbox.OutboxEvent;
import com.emrekiziltoprak.courier.outbox.OutboxPublisher;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;


public class KafkaOutboxPublisher implements OutboxPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;

    public KafkaOutboxPublisher(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void publishOutboxEvent(OutboxEvent event) {
        try {
            ProducerRecord record = new ProducerRecord<String, String>(event.topic(), event.aggregateId(), event.payload());
            if (event.traceparent() != null) {
                record.headers().add("traceparent", event.traceparent().getBytes(StandardCharsets.UTF_8));
            }
            kafkaTemplate.send(record).get(10, TimeUnit.SECONDS);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Kafka send interrupted for event " + event.id(), e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Kafka send failed for event " + event.id(), e);
        }
    }
}
