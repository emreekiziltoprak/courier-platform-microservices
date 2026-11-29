package com.emrekiziltoprak.courier.payment.service;

import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.command.payment.CapturePayment;
import com.emrekiziltoprak.courier.contract.event.Event;
import com.emrekiziltoprak.courier.contract.event.order.CancellationReason;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentAuthorizationFailed;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentAuthorized;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentCaptureFailed;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentCaptured;
import com.emrekiziltoprak.courier.contract.payment.Amount;
import com.emrekiziltoprak.courier.payment.bank.BankGateway;
import com.emrekiziltoprak.courier.payment.bank.BankGatewayResult;
import com.emrekiziltoprak.courier.payment.entity.Payment;
import com.emrekiziltoprak.courier.payment.repository.PaymentRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl {
    private final PaymentRepository repository;
    private final BankGateway bankGateway;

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
                yield new PaymentAuthorized(cmd.orderId());
            }
            case BankGatewayResult.Declined declined -> {
                newPayment.markAsAuthorizationFailed(declined.reason());
                repository.save(newPayment);
                yield new PaymentAuthorizationFailed(cmd.orderId(), declined.reason());
            }
            default -> throw new IllegalStateException("Unexpected value: " + result);
        };
    }

    //transforms authorized state to captured
    public Event capturePayment(CapturePayment cmd) {
        //1: find order with orderid
        //2: call gateway capture method,
        //2: if its succesful change its state to "captured"
        //3: save new payment state

        Optional<Payment> found = repository.findByOrderId(cmd.orderId());
        if (found.isEmpty()) {
            return new PaymentCaptureFailed(cmd.orderId(), "order cant be found.");
        }
        else {

            Payment payment = found.get();

            BankGatewayResult result = bankGateway.capture(payment.getAuthorizationRef(), cmd.captureAmount());

            return switch (result) {
                case BankGatewayResult.Captured captured -> {
                    payment.markAsCaptured(cmd.captureAmount().totalAmount());
                    repository.save(payment);
                    yield new PaymentCaptured(cmd.orderId(), payment.getId(), cmd.captureAmount());
                }
                case BankGatewayResult.Declined declined -> {
                    payment.markAsCaptureFailed(declined.reason());
                    repository.save(payment);
                    yield new PaymentCaptureFailed(cmd.orderId(), declined.reason());
                }
                default -> throw new IllegalStateException("Unexpected value: " + result);
            };
        }
    }
}
