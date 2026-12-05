package com.emrekiziltoprak.courier.outbox;

//incoming message from services
public record OutboxMessage(
        String aggregateType,
        String aggregateId,
        String eventType,
        String payload,
        String topic
        ) {}