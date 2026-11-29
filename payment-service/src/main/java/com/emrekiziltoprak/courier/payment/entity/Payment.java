package com.emrekiziltoprak.courier.payment.entity;

import com.emrekiziltoprak.courier.payment.model.TransitionResult;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "payment")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment {

    @Id
    private UUID id;

    @Column(name = "order_id", nullable = false, updatable = false)
    private UUID orderId;

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Column(nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, updatable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private PaymentStatus status;

    @Column(name = "authorization_ref", length = 64)
    private String authorizationRef;

    @Column(name = "captured_amount", precision = 19, scale = 4)
    private BigDecimal capturedAmount;

    @Column(name = "failure_reason")
    private String failureReason;

    @Version
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    private Payment(UUID orderId, UUID customerId, BigDecimal amount, Currency currency, Instant now) {
        this.id = UUID.randomUUID();
        this.orderId = Objects.requireNonNull(orderId, "orderId cant be null");
        this.customerId = Objects.requireNonNull(customerId, "customerId cant be null");
        this.amount = Objects.requireNonNull(amount, "amount cant be null");
        this.currency = Objects.requireNonNull(currency, "currency cant be null").getCurrencyCode();
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive, was " + amount);
        }
        this.status = PaymentStatus.INITIATED;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public static Payment initiate(UUID orderId, UUID customerId, BigDecimal amount, Currency currency) {
        return new Payment(orderId, customerId, amount, currency, Instant.now());
    }

    public TransitionResult markAsAuthorized(String authorizationRef) {
        Objects.requireNonNull(authorizationRef, "authorizationRef cant be null");
        if (status == PaymentStatus.AUTHORIZED) {
            if (authorizationRef.equals(this.authorizationRef)) {
                return new TransitionResult.Idempotent();
            }
            return new TransitionResult.Conflict(List.of(
                    "authorization reference mismatch, expected: " + this.authorizationRef
                            + " got: " + authorizationRef));
        }
        if (status != PaymentStatus.INITIATED) {
            return stale("authorization");
        }
        this.authorizationRef = authorizationRef;
        transitionTo(PaymentStatus.AUTHORIZED);
        return new TransitionResult.Applied();
    }

    public TransitionResult markAsAuthorizationFailed(String reason) {
        Objects.requireNonNull(reason, "reason cant be null");
        if (status == PaymentStatus.AUTHORIZATION_FAILED) {
            return new TransitionResult.Idempotent();
        }
        if (status != PaymentStatus.INITIATED) {
            return stale("authorization failure");
        }
        this.failureReason = reason;
        transitionTo(PaymentStatus.AUTHORIZATION_FAILED);
        return new TransitionResult.Applied();
    }

    public TransitionResult markAsCaptured(BigDecimal captureAmount) {
        Objects.requireNonNull(captureAmount, "captureAmount cant be null");
        if (captureAmount.signum() <= 0) {
            throw new IllegalArgumentException("captureAmount must be positive, was " + captureAmount);
        }
        if (status == PaymentStatus.CAPTURED) {
            if (capturedAmount.compareTo(captureAmount) == 0) {
                return new TransitionResult.Idempotent();
            }
            return new TransitionResult.Conflict(List.of(
                    "captured amount mismatch, expected: " + capturedAmount + " got: " + captureAmount));
        }
        if (isTerminal()) {
            return stale("capture");
        }
        requireStatus(PaymentStatus.AUTHORIZED, "mark as captured");
        if (captureAmount.compareTo(amount) > 0) {
            return new TransitionResult.Conflict(List.of(
                    "capture amount " + captureAmount + " exceeds authorized amount " + amount));
        }
        this.capturedAmount = captureAmount;
        transitionTo(PaymentStatus.CAPTURED);
        return new TransitionResult.Applied();
    }

    public TransitionResult markAsCaptureFailed(String reason) {
        Objects.requireNonNull(reason, "reason cant be null");
        if (status == PaymentStatus.CAPTURE_FAILED) {
            return new TransitionResult.Idempotent();
        }
        if (isTerminal() || status == PaymentStatus.CAPTURED) {
            return stale("capture failure");
        }
        requireStatus(PaymentStatus.AUTHORIZED, "mark as capture failed");
        this.failureReason = reason;
        transitionTo(PaymentStatus.CAPTURE_FAILED);
        return new TransitionResult.Applied();
    }

    public TransitionResult markAsCancelled() {
        if (status == PaymentStatus.CANCELLED) {
            return new TransitionResult.Idempotent();
        }
        if (isTerminal() || status == PaymentStatus.CAPTURED) {
            return stale("cancellation");
        }
        requireStatus(PaymentStatus.AUTHORIZED, "mark as cancelled");
        transitionTo(PaymentStatus.CANCELLED);
        return new TransitionResult.Applied();
    }

    public Currency getCurrency() {
        return Currency.getInstance(currency);
    }

    private boolean isTerminal() {
        return status == PaymentStatus.AUTHORIZATION_FAILED
                || status == PaymentStatus.CAPTURE_FAILED
                || status == PaymentStatus.CANCELLED;
    }

    private TransitionResult stale(String transition) {
        return new TransitionResult.Stale(transition + " would regress from " + status);
    }

    private void transitionTo(PaymentStatus next) {
        this.status = next;
        this.updatedAt = Instant.now();
    }

    private void requireStatus(PaymentStatus expected, String action) {
        if (status != expected) {
            throw new IllegalStateException(
                    "cannot " + action + " payment of order " + orderId + " in status " + status);
        }
    }
}
