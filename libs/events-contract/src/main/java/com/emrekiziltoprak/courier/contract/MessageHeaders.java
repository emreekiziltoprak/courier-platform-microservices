package com.emrekiziltoprak.courier.contract;

import java.time.Instant;
import java.util.UUID;

public record MessageHeaders(
        UUID messageId,
        Instant occurredAt,
        String source,
        UUID correlationId,
        int version,
        String type
) {}