package com.emrekiziltoprak.courier.contract;

import java.util.Objects;

public record Envelope<T extends Message>(
        MessageHeaders headers, T payload
) {
    public Envelope {
        Objects.requireNonNull(headers);
        Objects.requireNonNull(payload);
    }
}