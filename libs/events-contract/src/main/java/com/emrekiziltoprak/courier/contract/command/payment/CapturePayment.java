package com.emrekiziltoprak.courier.contract.command.payment;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.command.Command;
import com.emrekiziltoprak.courier.contract.payment.Amount;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "CapturePayment")
public record CapturePayment(UUID orderId, Amount captureAmount) implements Command {

    public CapturePayment {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(captureAmount, "totalAmount cant be null");
    }
}
