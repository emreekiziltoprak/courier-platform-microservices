package com.emrekiziltoprak.courier.payment.service;

import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.command.payment.CancelPayment;
import com.emrekiziltoprak.courier.contract.command.payment.CapturePayment;
import com.emrekiziltoprak.courier.contract.event.Event;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentAuthorizationFailed;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentAuthorized;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentCancelRejected;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentCancelled;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentCaptureFailed;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentCaptured;
import com.emrekiziltoprak.courier.contract.payment.Amount;
import com.emrekiziltoprak.courier.outbox.OutboxWriter;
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

    @Mock
    private OutboxWriter outboxWriter;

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

        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);

        Mockito.when(gateway.authorize(Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any())
        ).thenReturn(approved);

        Event result = paymentService.authorizePayment(new AuthorizePayment(idempotencyKey,
                orderId, customerId, totalAmount));

        verify(paymentRepository).save(captor.capture());

        assertThat(captor.getValue().getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);

        assertThat(captor.getValue().getOrderId()).isEqualTo(orderId);

        assertThat(result).isInstanceOf(PaymentAuthorized.class);
    }

    ;

    @Test
    void shouldReturnPaymentAuthorizationFailedEventWhenBankDeclines() {
        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);

        //mock behaviour of gateBway service and return declined
        when(gateway.authorize(Mockito.anyString(), Mockito.any(), Mockito.any(), Mockito.any()))
                .thenReturn(new BankGatewayResult.Declined(""));

        Event result = paymentService.authorizePayment(new AuthorizePayment(idempotencyKey,
                orderId, customerId, totalAmount));


        //control whether the result of failure is written to dob

        verify(paymentRepository).save(captor.capture());

        assertThat(captor.getValue().getStatus()).isEqualTo(PaymentStatus.AUTHORIZATION_FAILED);
        assertThat(captor.getValue().getOrderId()).isEqualTo(orderId);
        assertThat(result).isInstanceOf(PaymentAuthorizationFailed.class);
    }

    @Test
    void shouldReturnPaymentCapturedEventWhenBankCaptures() {
        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);

        Payment newPayment = Payment.initiate(orderId, customerId,
                totalAmount.totalAmount(),
                totalAmount.currency());
        newPayment.markAsAuthorized(authRef);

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

    @Test
    void shouldReturnPaymentCaptureFailedEventWhenOrderCantBeFound() {

        when(paymentRepository.findByOrderId(orderId)).thenReturn(Optional.empty());

        Event event = paymentService.capturePayment(new CapturePayment(orderId, totalAmount));

        assertThat(event).isInstanceOf(PaymentCaptureFailed.class);

    }

    @Test
    void shouldReturnPaymentCaptureFailedEventWhenBankDeclines() {
        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);

        //the payment should exist before
        Payment newPayment = Payment.initiate(orderId, customerId,
                totalAmount.totalAmount(),
                totalAmount.currency());
        newPayment.markAsAuthorized(authRef);

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.of(newPayment));

        when(gateway.capture(authRef, totalAmount))
                .thenReturn(new BankGatewayResult.Declined(""));


        Event result = paymentService.capturePayment(new CapturePayment(orderId, totalAmount));
        verify(paymentRepository).save(captor.capture());

        assertThat(captor.getValue().getStatus()).isEqualTo(PaymentStatus.CAPTURE_FAILED);
        assertThat(result).isInstanceOf(PaymentCaptureFailed.class);

    }

    @Test
    void shouldReleaseTheBlockAndReturnPaymentCancelledWhenPaymentIsAuthorized() {
        Payment payment = authorizedPayment();
        when(paymentRepository.findByOrderId(orderId)).thenReturn(Optional.of(payment));

        Event result = paymentService.cancelPayment(new CancelPayment(orderId));

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CANCELLED);
        assertThat(result).isEqualTo(new PaymentCancelled(orderId));
        verify(gateway).cancel(authRef);
        verify(outboxWriter).writeToDB(any(), any(), eq(result));
    }

    @Test
    void shouldNotCallTheBankAgainWhenPaymentIsAlreadyCancelled() {
        Payment payment = authorizedPayment();
        payment.markAsCancelled();
        when(paymentRepository.findByOrderId(orderId)).thenReturn(Optional.of(payment));

        Event result = paymentService.cancelPayment(new CancelPayment(orderId));

        assertThat(result).isEqualTo(new PaymentCancelled(orderId));
        verify(gateway, never()).cancel(any());
        verify(outboxWriter).writeToDB(any(), any(), eq(result));
    }

    @Test
    void shouldReturnPaymentCancelledWhenThereIsNoBlockToRelease() {
        Payment declined = Payment.initiate(orderId, customerId, totalAmount.totalAmount(), totalAmount.currency());
        declined.markAsAuthorizationFailed("INSUFFICIENT_FUNDS");
        when(paymentRepository.findByOrderId(orderId)).thenReturn(Optional.empty(), Optional.of(declined));

        assertThat(paymentService.cancelPayment(new CancelPayment(orderId))).isEqualTo(new PaymentCancelled(orderId));
        assertThat(paymentService.cancelPayment(new CancelPayment(orderId))).isEqualTo(new PaymentCancelled(orderId));

        assertThat(declined.getStatus()).isEqualTo(PaymentStatus.AUTHORIZATION_FAILED);
        verify(gateway, never()).cancel(any());
    }

    @Test
    void shouldReturnPaymentCancelRejectedWhenPaymentIsCaptured() {
        Payment payment = authorizedPayment();
        payment.markAsCaptured(totalAmount.totalAmount());
        when(paymentRepository.findByOrderId(orderId)).thenReturn(Optional.of(payment));

        Event result = paymentService.cancelPayment(new CancelPayment(orderId));

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CAPTURED);
        assertThat(result).isEqualTo(new PaymentCancelRejected(orderId));
        verify(gateway, never()).cancel(any());
        verify(outboxWriter).writeToDB(any(), any(), eq(result));
    }

    private Payment authorizedPayment() {
        Payment payment = Payment.initiate(orderId, customerId, totalAmount.totalAmount(), totalAmount.currency());
        payment.markAsAuthorized(authRef);
        return payment;
    }

}