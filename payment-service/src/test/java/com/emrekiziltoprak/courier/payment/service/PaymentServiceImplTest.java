package com.emrekiziltoprak.courier.payment.service;

import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.event.Event;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentAuthorized;
import com.emrekiziltoprak.courier.contract.payment.Amount;
import com.emrekiziltoprak.courier.payment.bank.BankGateway;
import com.emrekiziltoprak.courier.payment.bank.BankGatewayResult;
import com.emrekiziltoprak.courier.payment.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private BankGateway gateway;



    @InjectMocks
    private PaymentServiceImpl paymentService;

    @Test
    void shouldReturnPaymentAuthorizedEventWhenBankApproves() {
        UUID orderId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        String idempotencyKey = orderId.toString() + customerId.toString();
        Amount totalAmount = new Amount(new BigDecimal("300"), Currency.getInstance("TRY"));

        BankGatewayResult.Approved approved = new BankGatewayResult.Approved("payment-123");

        Mockito.when(gateway.authorize(Mockito.any(), Mockito.any(),Mockito.any(),Mockito.any())
        ).thenReturn(approved);


        Event result = paymentService.authorizePayment(new AuthorizePayment(idempotencyKey,
                orderId, customerId, totalAmount));

        assertThat(result).isInstanceOf(PaymentAuthorized.class);
    };


}