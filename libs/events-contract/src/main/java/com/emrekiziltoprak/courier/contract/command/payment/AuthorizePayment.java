package com.emrekiziltoprak.courier.contract.command.payment;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.command.Command;
import com.emrekiziltoprak.courier.contract.payment.Amount;

import java.util.Currency;
import java.util.Objects;
import java.util.UUID;

@MessageType(name = "AuthorizePayment")
public record AuthorizePayment(String idempotencyKey,UUID orderId, UUID customerId, Amount totalAmount) implements Command {

    public AuthorizePayment {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("Idempotency key cant be null or blank.");
        }
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(customerId, "customerId cant be null");
        Objects.requireNonNull(totalAmount, "totalAmount cant be null");
    }
}
