package com.emrekiziltoprak.courier.contract;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record MessageHeaders(
        UUID messageId,
        Instant occurredAt,
        String source,
        UUID correlationId,
        int version,
        String type
) {

    public MessageHeaders {
        Objects.requireNonNull(messageId, "messageId cant be null");
        Objects.requireNonNull(occurredAt, "occurredAt cant be null");
        Objects.requireNonNull(source, "source cant be null");
        Objects.requireNonNull(correlationId, "correlationId cant be null");
        Objects.requireNonNull(type, "type cant be null");
    }
}