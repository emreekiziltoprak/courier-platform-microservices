CREATE TABLE stock (
    product_id UUID        PRIMARY KEY,
    available  INTEGER     NOT NULL CHECK (available >= 0),
    reserved   INTEGER     NOT NULL DEFAULT 0 CHECK (reserved >= 0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE stock_reservation (
    order_id   UUID        NOT NULL,
    product_id UUID        NOT NULL REFERENCES stock (product_id),
    quantity   INTEGER     NOT NULL CHECK (quantity > 0),
    status     VARCHAR(16) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (order_id, product_id),
    CONSTRAINT ck_stock_reservation_status CHECK (status IN ('RESERVED', 'RELEASED', 'CONSUMED'))
);
