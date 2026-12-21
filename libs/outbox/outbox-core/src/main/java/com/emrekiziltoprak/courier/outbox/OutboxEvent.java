package com.emrekiziltoprak.courier.outbox;

import java.time.OffsetDateTime;
import java.util.UUID;

public record OutboxEvent(
        UUID id,
        String aggregateType,
        String aggregateId,
        String eventType,
        String payload,
        OutboxStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime publishedAt,
        OffsetDateTime nextAttemptAt,
        int retryCount, String lastError,
        String topic,
        String traceparent
)  {}