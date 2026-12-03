package com.emrekiziltoprak.courier.contract;

import java.util.Objects;

public record Envelope<T extends Message>(
        MessageHeaders headers, T payload

) {
    public Envelope {
        Objects.requireNonNull(headers, "headers cant be null");
        Objects.requireNonNull(payload, "payload cant be null");
    }
}