package com.emrekiziltoprak.courier.payment.service;

import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.command.payment.CapturePayment;
import com.emrekiziltoprak.courier.contract.event.Event;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentAuthorized;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentCaptured;
import com.emrekiziltoprak.courier.contract.payment.Amount;
import com.emrekiziltoprak.courier.payment.bank.BankGateway;
import com.emrekiziltoprak.courier.payment.bank.BankGatewayResult;
import com.emrekiziltoprak.courier.payment.entity.Payment;
import com.emrekiziltoprak.courier.payment.entity.PaymentStatus;
import com.emrekiziltoprak.courier.payment.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private BankGateway gateway;


    @InjectMocks
    private PaymentServiceImpl paymentService;

    UUID orderId = UUID.randomUUID();
    UUID customerId = UUID.randomUUID();
    String idempotencyKey = orderId.toString() + customerId.toString();
    Amount totalAmount = new Amount(new BigDecimal("300"), Currency.getInstance("TRY"));
    String authRef = "123";
    BankGatewayResult.Approved approved = new BankGatewayResult.Approved("payment-123");

    @Test
    void shouldReturnPaymentAuthorizedEventWhenBankApproves() {

        ArgumentCaptor<Payment> captor= ArgumentCaptor.forClass(Payment.class);

        Mockito.when(gateway.authorize(Mockito.any(), Mockito.any(),Mockito.any(),Mockito.any())
        ).thenReturn(approved);

        Event result = paymentService.authorizePayment(new AuthorizePayment(idempotencyKey,
                orderId, customerId, totalAmount));

        verify(paymentRepository).save(captor.capture());

        assertThat(captor.getValue().getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);

        assertThat(captor.getValue().getOrderId()).isEqualTo(orderId);

        assertThat(result).isInstanceOf(PaymentAuthorized.class);
    };

    @Test
    void shouldReturnPaymentCapturedEventWhenBankCaptures() {
        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);

        Payment newPayment = Payment.authorized(orderId, customerId,
                totalAmount.totalAmount(),
                totalAmount.currency(),
                authRef
                );

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.of(newPayment));
        when(gateway.capture(authRef, totalAmount))
                .thenReturn(new BankGatewayResult.Captured());

        Event result = paymentService.capturePayment(new CapturePayment(orderId, totalAmount));

        verify(paymentRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(PaymentStatus.CAPTURED);
        assertThat(captor.getValue().getOrderId()).isEqualTo(orderId);
        assertThat(result).isInstanceOf(PaymentCaptured.class);


    }


}