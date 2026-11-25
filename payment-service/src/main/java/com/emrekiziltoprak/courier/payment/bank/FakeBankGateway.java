package com.emrekiziltoprak.courier.payment.bank;

import com.emrekiziltoprak.courier.contract.payment.Amount;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class FakeBankGateway implements BankGateway {

    static final BigDecimal LIMIT = new BigDecimal("1000");

    private final Map<String, StoredAuthorization> authorizations = new ConcurrentHashMap<>();

    @Override
    public BankGatewayResult authorize(String idempotencyKey, UUID orderId, UUID customerId,
                                       Amount amount) {
        Objects.requireNonNull(idempotencyKey, "idempotencyKey cant be null");
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(customerId, "customerId cant be null");
        Objects.requireNonNull(amount, "amount cant be null");

        StoredAuthorization stored = authorizations.computeIfAbsent(idempotencyKey,
                key -> new StoredAuthorization(orderId, customerId, amount.totalAmount(),
                        amount.currency(),
                        decide(orderId, customerId, amount.totalAmount(), amount.currency())));

        if (!stored.sameRequest(orderId, customerId, amount.totalAmount(), amount.currency())) {
            throw new IdempotencyKeyReusedException(idempotencyKey);
        }
        return stored.result();
    }

    private BankGatewayResult decide(UUID orderId, UUID customerId, BigDecimal amount, Currency currency) {
        if (amount.compareTo(LIMIT) > 0) {
            log.info("Bank declined {} {} for order {} (customer {})", amount, currency, orderId, customerId);
            return new BankGatewayResult.Declined("INSUFFICIENT_FUNDS");
        }
        String ref = "AUTH-" + UUID.randomUUID();
        log.info("Bank blocked {} {} for order {} (customer {}) -> {}", amount, currency, orderId, customerId, ref);
        return new BankGatewayResult.Approved(ref);
    }

    @Override
    public BankGatewayResult capture(String authorizationRef, BigDecimal amount) {
        Objects.requireNonNull(authorizationRef, "authorizationRef cant be null");
        Objects.requireNonNull(amount, "amount cant be null");
        log.info("Bank captured {} on {}", amount, authorizationRef);
        return new BankGatewayResult.Captured();
    }

    @Override
    public void cancel(String authorizationRef) {
        Objects.requireNonNull(authorizationRef, "authorizationRef cant be null");
        log.info("Bank released block {}", authorizationRef);
    }

    private record StoredAuthorization(UUID orderId, UUID customerId, BigDecimal amount, Currency currency,
                                       BankGatewayResult result) {

        boolean sameRequest(UUID otherOrderId, UUID otherCustomerId, BigDecimal otherAmount, Currency otherCurrency) {
            return orderId.equals(otherOrderId)
                    && customerId.equals(otherCustomerId)
                    && amount.compareTo(otherAmount) == 0
                    && currency.equals(otherCurrency);
        }
    }
}
