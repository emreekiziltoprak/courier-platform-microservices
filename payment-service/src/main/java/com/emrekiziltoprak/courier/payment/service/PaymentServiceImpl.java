package com.emrekiziltoprak.courier.payment.service;

import com.emrekiziltoprak.courier.contract.Envelope;
import com.emrekiziltoprak.courier.contract.MessageHeaders;
import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.Topics;
import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.command.payment.CapturePayment;
import com.emrekiziltoprak.courier.contract.event.Event;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentAuthorizationFailed;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentAuthorized;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentCaptureFailed;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentCaptured;
import com.emrekiziltoprak.courier.outbox.OutboxMessage;
import com.emrekiziltoprak.courier.outbox.OutboxWriter;
import com.emrekiziltoprak.courier.payment.bank.BankGateway;
import com.emrekiziltoprak.courier.payment.bank.BankGatewayResult;
import com.emrekiziltoprak.courier.payment.entity.Payment;
import com.emrekiziltoprak.courier.payment.repository.PaymentRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository repository;
    private final BankGateway bankGateway;
    private final OutboxWriter outboxWriter;
    private final ObjectMapper objectMapper;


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
                    outboxWriter.writeToDB(toOutboxMessage(event));
                    yield event;
                }
                case BankGatewayResult.Declined declined -> {
                    newPayment.markAsAuthorizationFailed(declined.reason());
                    repository.save(newPayment);
                    Event event = new PaymentAuthorizationFailed(cmd.orderId(), declined.reason());
                    outboxWriter.writeToDB(toOutboxMessage(event));
                    yield event;
            }
            default -> throw new IllegalStateException("Unexpected value: " + result);
        };
    }

    private OutboxMessage toOutboxMessage(Event event) {
        //get annotation info
        MessageType type = event.getClass().getAnnotation(MessageType.class);
        //instantiate headers
        MessageHeaders headers = new MessageHeaders(
                UUID.randomUUID(), Instant.now(), "payment-service", event.orderId(), type.version(), type.name());
        //create envelope as string
        String payload = objectMapper.writeValueAsString(new Envelope<>(headers, event));
        return new OutboxMessage("Payment", event.orderId().toString(), type.name(), payload,
                Topics.PAYMENT_EVENTS);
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
            outboxWriter.writeToDB(toOutboxMessage(event));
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
                    outboxWriter.writeToDB(toOutboxMessage(event));
                    yield event;
                }
                case BankGatewayResult.Declined declined -> {
                    payment.markAsCaptureFailed(declined.reason());
                    repository.save(payment);
                    Event event = new PaymentCaptureFailed(cmd.orderId(), declined.reason());
                    outboxWriter.writeToDB(toOutboxMessage(event));
                    yield event;
                }
                default -> throw new IllegalStateException("Unexpected value: " + result);
            };
        }
    }
}
