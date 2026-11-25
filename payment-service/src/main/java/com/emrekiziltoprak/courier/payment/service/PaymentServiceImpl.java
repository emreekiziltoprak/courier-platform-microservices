package com.emrekiziltoprak.courier.payment.service;

import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.event.Event;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentAuthorizationFailed;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentAuthorized;
import com.emrekiziltoprak.courier.payment.bank.BankGateway;
import com.emrekiziltoprak.courier.payment.bank.BankGatewayResult;
import com.emrekiziltoprak.courier.payment.entity.Payment;
import com.emrekiziltoprak.courier.payment.repository.PaymentRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl {
    private final PaymentRepository repository;
    private final BankGateway bankGateway;

    @Transactional
    public Event authorizePayment(AuthorizePayment cmd) {

        Optional<Payment> payment = repository.findByOrderId(cmd.orderId());

        if(payment.isPresent()) {
            return new PaymentAuthorized(cmd.orderId());
        }

        BankGatewayResult result = bankGateway.authorize(
               cmd.idempotencyKey(),
               cmd.orderId(),
               cmd.customerId(),
               cmd.totalAmount());

        return switch (result) {
            case BankGatewayResult.Approved approved -> new PaymentAuthorized(cmd.orderId());
            case BankGatewayResult.Declined declined -> new PaymentAuthorizationFailed(cmd.orderId(), "");
            default -> throw new IllegalStateException("Unexpected value: " + result);
        };
    }

}
