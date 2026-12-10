package com.emrekiziltoprak.courier.outbox;

import com.emrekiziltoprak.courier.contract.Envelope;
import com.emrekiziltoprak.courier.contract.Message;
import com.emrekiziltoprak.courier.contract.MessageHeaders;
import com.emrekiziltoprak.courier.contract.MessageType;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class OutboxMessageFactory {

    private final ObjectMapper objectMapper;
    private final String source;

    public OutboxMessageFactory(ObjectMapper objectMapper, String source) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper cant be null");
        this.source = Objects.requireNonNull(source, "source cant be null");
    }

    public OutboxMessage create(String aggregateType, String topic, Message message) {
        Objects.requireNonNull(aggregateType, "aggregateType cant be null");
        Objects.requireNonNull(topic, "topic cant be null");
        Objects.requireNonNull(message, "message cant be null");

        MessageType type = message.getClass().getAnnotation(MessageType.class);
        if (type == null) {
            throw new IllegalArgumentException(
                    message.getClass().getSimpleName() + " is missing @MessageType");
        }

        MessageHeaders headers = new MessageHeaders(
                UUID.randomUUID(), Instant.now(), source, message.orderId(), type.version(), type.name());
        String payload = objectMapper.writeValueAsString(new Envelope<>(headers, message));

        return new OutboxMessage(aggregateType, message.orderId().toString(), type.name(), payload, topic);
    }
}
