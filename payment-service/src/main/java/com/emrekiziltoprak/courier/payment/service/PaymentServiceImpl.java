package com.emrekiziltoprak.courier.payment.service;

import com.emrekiziltoprak.courier.contract.Topics;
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
import com.emrekiziltoprak.courier.domain.TransitionResult;
import com.emrekiziltoprak.courier.outbox.OutboxWriter;
import com.emrekiziltoprak.courier.payment.bank.BankGateway;
import com.emrekiziltoprak.courier.payment.bank.BankGatewayResult;
import com.emrekiziltoprak.courier.payment.entity.Payment;
import com.emrekiziltoprak.courier.payment.entity.PaymentStatus;
import com.emrekiziltoprak.courier.payment.repository.PaymentRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository repository;
    private final BankGateway bankGateway;
    private final OutboxWriter outboxWriter;


    @Transactional
    public Event authorizePayment(AuthorizePayment cmd) {

        Optional<Payment> payment = repository.findByOrderId(cmd.orderId());

        if (payment.isPresent()) {
            Payment existing = payment.get();
            return switch (existing.getStatus()) {
                case AUTHORIZED -> new PaymentAuthorized(cmd.orderId());
                case AUTHORIZATION_FAILED -> new PaymentAuthorizationFailed(cmd.orderId(), existing.getFailureReason());
                default -> throw new IllegalStateException(
                        "unexpected status " + existing.getStatus() + " for order " + cmd.orderId());
            };
        }

        Payment newPayment = Payment.initiate(cmd.orderId(), cmd.customerId(),
                cmd.totalAmount().totalAmount(), cmd.totalAmount().currency());

        BankGatewayResult result = bankGateway.authorize(
                cmd.idempotencyKey(),
                cmd.orderId(),
                cmd.customerId(),
                cmd.totalAmount());

        return switch (result) {
                case BankGatewayResult.Approved approved -> {
                    newPayment.markAsAuthorized(approved.authorizationRef());
                    repository.save(newPayment);
                    Event event = new PaymentAuthorized(cmd.orderId());
                    outboxWriter.writeToDB("Payment", Topics.PAYMENT_EVENTS, event);
                    yield event;
                }
                case BankGatewayResult.Declined declined -> {
                    newPayment.markAsAuthorizationFailed(declined.reason());
                    repository.save(newPayment);
                    Event event = new PaymentAuthorizationFailed(cmd.orderId(), declined.reason());
                    outboxWriter.writeToDB("Payment", Topics.PAYMENT_EVENTS, event);
                    yield event;
            }
            default -> throw new IllegalStateException("Unexpected value: " + result);
        };
    }

    //transforms authorized state to captured
    @Override
    @Transactional
    public Event capturePayment(CapturePayment cmd) {
        //1: find order with orderid
        //2: call gateway capture method,
        //2: if its succesful change its state to "captured"
        //3: save new payment state

        Optional<Payment> found = repository.findByOrderId(cmd.orderId());
        if (found.isEmpty()) {
            Event event = new PaymentCaptureFailed(cmd.orderId(), "order cant be found.");
            outboxWriter.writeToDB("Payment", Topics.PAYMENT_EVENTS, event);
            return event;
        }
        else {

            Payment payment = found.get();

            BankGatewayResult result = bankGateway.capture(payment.getAuthorizationRef(), cmd.captureAmount());

            return switch (result) {
                case BankGatewayResult.Captured captured -> {
                    payment.markAsCaptured(cmd.captureAmount().totalAmount());
                    repository.save(payment);
                    Event event = new PaymentCaptured(cmd.orderId(), payment.getId(), cmd.captureAmount());
                    outboxWriter.writeToDB("Payment", Topics.PAYMENT_EVENTS, event);
                    yield event;
                }
                case BankGatewayResult.Declined declined -> {
                    payment.markAsCaptureFailed(declined.reason());
                    repository.save(payment);
                    Event event = new PaymentCaptureFailed(cmd.orderId(), declined.reason());
                    outboxWriter.writeToDB("Payment", Topics.PAYMENT_EVENTS, event);
                    yield event;
                }
                default -> throw new IllegalStateException("Unexpected value: " + result);
            };
        }
    }

    @Override
    @Transactional
    public Event cancelPayment(CancelPayment cmd) {
        Objects.requireNonNull(cmd, "cmd cant be null");
        Event event = repository.findByOrderId(cmd.orderId())
                .map(this::cancel)
                .orElseGet(() -> new PaymentCancelled(cmd.orderId()));
        outboxWriter.writeToDB("Payment", Topics.PAYMENT_EVENTS, event);
        return event;
    }

    private Event cancel(Payment payment) {
        if (payment.getStatus() == PaymentStatus.AUTHORIZATION_FAILED) {
            return new PaymentCancelled(payment.getOrderId());
        }
        return switch (payment.markAsCancelled()) {
            case TransitionResult.Applied applied -> {
                bankGateway.cancel(payment.getAuthorizationRef());
                yield new PaymentCancelled(payment.getOrderId());
            }
            case TransitionResult.Idempotent idempotent -> new PaymentCancelled(payment.getOrderId());
            case TransitionResult.Stale stale -> rejectCancel(payment, stale.reason());
            case TransitionResult.Conflict conflict -> rejectCancel(payment, String.join(", ", conflict.details()));
        };
    }

    private Event rejectCancel(Payment payment, String reason) {
        log.warn("Payment of order {} cant be cancelled: {}", payment.getOrderId(), reason);
        return new PaymentCancelRejected(payment.getOrderId());
    }
}
