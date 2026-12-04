CREATE TABLE orders (
    id                  UUID             PRIMARY KEY,
    customer_id         UUID             NOT NULL,
    status              VARCHAR(32)      NOT NULL,
    total_amount        NUMERIC(19, 4)   NOT NULL CHECK (total_amount > 0),
    currency            CHAR(3)          NOT NULL,
    pickup_lat          DOUBLE PRECISION NOT NULL,
    pickup_lon          DOUBLE PRECISION NOT NULL,
    dropoff_lat         DOUBLE PRECISION NOT NULL,
    dropoff_lon         DOUBLE PRECISION NOT NULL,
    courier_id          UUID,
    delivery_id         UUID,
    cancellation_reason VARCHAR(32),
    version             BIGINT           NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ      NOT NULL,
    updated_at          TIMESTAMPTZ      NOT NULL,

    CONSTRAINT ck_orders_status CHECK (status IN (
        'PENDING', 'STOCK_RESERVED', 'PAYMENT_AUTHORIZED', 'COURIER_ASSIGNED', 'DELIVERY_ASSIGNED',
        'PICKED_UP', 'COMPLETED', 'CANCELLING', 'CANCELLED', 'PAYMENT_DUE'
    ))
);

CREATE TABLE order_item (
    order_id   UUID    NOT NULL REFERENCES orders (id),
    product_id UUID    NOT NULL,
    quantity   INTEGER NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (order_id, product_id)
);
