package com.emrekiziltoprak.courier.payment.bank;

import com.emrekiziltoprak.courier.contract.payment.Amount;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.UUID;


public interface BankGateway {

    BankGatewayResult authorize(String idempotencyKey, UUID orderId, UUID customerId,
                                Amount amount);

    BankGatewayResult capture(String authorizationRef, BigDecimal amount);

    void cancel(String authorizationRef);
}
