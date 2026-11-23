package com.emrekiziltoprak.courier.contract.command.payment;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.command.Command;
import com.emrekiziltoprak.courier.contract.payment.Amount;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "AuthorizePayment")
public record AuthorizePayment(UUID orderId, UUID customerId, Amount totalAmount) implements Command {

    public AuthorizePayment {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(customerId, "customerId cant be null");
        Objects.requireNonNull(totalAmount, "totalAmount cant be null");
    }
}
