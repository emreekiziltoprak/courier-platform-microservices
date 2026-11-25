package com.emrekiziltoprak.courier.payment.entity;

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
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.Objects;
import java.util.UUID;

/**
 * One payment per order. State changes only go through the methods below,
 * so an invalid transition (e.g. cancel after capture) can't be written by accident.
 *
 * <pre>
 * AUTHORIZED ──capture──▶ CAPTURED
 *     │ └──capture rejected──▶ CAPTURE_FAILED
 *     └──cancel──▶ CANCELLED
 * AUTHORIZATION_FAILED (end state)
 * </pre>
 */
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

    // CHAR(3) in the table; Hibernate would otherwise expect VARCHAR and fail validation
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

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    private Payment(UUID orderId, UUID customerId, BigDecimal amount, Currency currency, PaymentStatus status) {
        this.id = UUID.randomUUID();
        this.orderId = Objects.requireNonNull(orderId, "orderId cant be null");
        this.customerId = Objects.requireNonNull(customerId, "customerId cant be null");
        this.amount = Objects.requireNonNull(amount, "amount cant be null");
        this.currency = Objects.requireNonNull(currency, "currency cant be null").getCurrencyCode();
        this.status = status;
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive, was " + amount);
        }
    }

    /** The bank blocked the amount. */
    public static Payment authorized(UUID orderId, UUID customerId, BigDecimal amount, Currency currency,
                                     String authorizationRef) {
        Payment payment = new Payment(orderId, customerId, amount, currency, PaymentStatus.AUTHORIZED);
        payment.authorizationRef = Objects.requireNonNull(authorizationRef, "authorizationRef cant be null");
        return payment;
    }

    /** The bank said no. Stored too, so a duplicate AuthorizePayment gets the same answer. */
    public static Payment authorizationFailed(UUID orderId, UUID customerId, BigDecimal amount, Currency currency,
                                              String reason) {
        Payment payment = new Payment(orderId, customerId, amount, currency, PaymentStatus.AUTHORIZATION_FAILED);
        payment.failureReason = Objects.requireNonNull(reason, "reason cant be null");
        return payment;
    }

    /** AUTHORIZED → CAPTURED. A repeated capture is ignored. */
    public void capture(BigDecimal captureAmount) {
        Objects.requireNonNull(captureAmount, "captureAmount cant be null");
        if (status == PaymentStatus.CAPTURED) {
            return;
        }
        requireStatus(PaymentStatus.AUTHORIZED, "capture");
        if (captureAmount.signum() <= 0 || captureAmount.compareTo(amount) > 0) {
            throw new IllegalArgumentException(
                    "captureAmount must be > 0 and <= " + amount + ", was " + captureAmount);
        }
        this.capturedAmount = captureAmount;
        this.status = PaymentStatus.CAPTURED;
    }

    /** AUTHORIZED → CAPTURE_FAILED: the bank refused to capture (e.g. card cancelled). */
    public void markCaptureFailed(String reason) {
        Objects.requireNonNull(reason, "reason cant be null");
        requireStatus(PaymentStatus.AUTHORIZED, "mark capture failed");
        this.failureReason = reason;
        this.status = PaymentStatus.CAPTURE_FAILED;
    }

    /**
     * AUTHORIZED → CANCELLED. A compensation: repeating it is harmless.
     * After capture the money is taken, so cancel is refused (that would be a refund).
     */
    public void cancel() {
        if (status == PaymentStatus.CANCELLED) {
            return;
        }
        requireStatus(PaymentStatus.AUTHORIZED, "cancel");
        this.status = PaymentStatus.CANCELLED;
    }

    public boolean canBeCancelled() {
        return status == PaymentStatus.AUTHORIZED || status == PaymentStatus.CANCELLED;
    }

    private void requireStatus(PaymentStatus expected, String action) {
        if (status != expected) {
            throw new IllegalStateException(
                    "cannot " + action + " payment of order " + orderId + " in status " + status);
        }
    }

    /** Stored as the ISO code; Lombok skips its own getter because this one exists. */
    public Currency getCurrency() {
        return Currency.getInstance(currency);
    }
}
