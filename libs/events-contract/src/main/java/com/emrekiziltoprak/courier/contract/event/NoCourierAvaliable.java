package com.emrekiziltoprak.courier.contract.event;

import com.emrekiziltoprak.courier.contract.MessageType;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "NoCourierAvailable")
public record NoCourierAvaliable(
        UUID orderId,
        String reason
) implements Event {

    public NoCourierAvaliable {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(reason, "reason cant be null");
    }
}
