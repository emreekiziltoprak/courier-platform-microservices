package com.emrekiziltoprak.courier.payment.bank;

public class IdempotencyKeyReusedException extends RuntimeException {

    public IdempotencyKeyReusedException(String idempotencyKey) {
        super("idempotency key " + idempotencyKey + " was already used for a different request");
    }
}
