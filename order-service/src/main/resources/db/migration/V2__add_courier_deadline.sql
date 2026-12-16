ALTER TABLE orders ADD COLUMN courier_deadline TIMESTAMPTZ;

CREATE INDEX ix_orders_courier_deadline ON orders (courier_deadline)
    WHERE status = 'PAYMENT_AUTHORIZED';
