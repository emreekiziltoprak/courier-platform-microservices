CREATE TABLE payment (
    id                 UUID           PRIMARY KEY,
    order_id           UUID           NOT NULL,
    customer_id        UUID           NOT NULL,
    amount             NUMERIC(19, 4) NOT NULL,
    currency           CHAR(3)        NOT NULL,
    status             VARCHAR(32)    NOT NULL,
    authorization_ref  VARCHAR(64),
    captured_amount    NUMERIC(19, 4),
    failure_reason     VARCHAR(255),
    version            BIGINT         NOT NULL DEFAULT 0,
    created_at         TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ    NOT NULL DEFAULT now(),

    -- One payment per order: CancelPayment / CapturePayment find it by order_id
    CONSTRAINT uq_payment_order UNIQUE (order_id),
    CONSTRAINT ck_payment_amount CHECK (amount > 0),
    CONSTRAINT ck_payment_captured_amount CHECK (captured_amount IS NULL OR (captured_amount > 0 AND captured_amount <= amount)),
    CONSTRAINT ck_payment_status CHECK (status IN (
        'AUTHORIZED', 'AUTHORIZATION_FAILED', 'CAPTURED', 'CAPTURE_FAILED', 'CANCELLED'
    )),
    -- The bank's reference exists exactly when the bank said yes
    CONSTRAINT ck_payment_authorization_ref CHECK (
        (status = 'AUTHORIZATION_FAILED') = (authorization_ref IS NULL)
    )
);
