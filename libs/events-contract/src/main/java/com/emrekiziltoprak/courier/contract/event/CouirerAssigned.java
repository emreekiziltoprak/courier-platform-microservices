package com.emrekiziltoprak.courier.contract.event;

import com.emrekiziltoprak.courier.contract.MessageHeaders;

import java.util.UUID;

public record CouirerAssigned(
        MessageHeaders headers,
        UUID deliveryId,
        UUID courierId
) {
}
