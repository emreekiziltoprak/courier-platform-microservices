ALTER TABLE payment DROP CONSTRAINT ck_payment_status;
ALTER TABLE payment ADD CONSTRAINT ck_payment_status CHECK (status IN (
    'INITIATED', 'AUTHORIZED', 'AUTHORIZATION_FAILED', 'CAPTURED', 'CAPTURE_FAILED', 'CANCELLED'
));

ALTER TABLE payment DROP CONSTRAINT ck_payment_authorization_ref;
ALTER TABLE payment ADD CONSTRAINT ck_payment_authorization_ref CHECK (
    (status IN ('INITIATED', 'AUTHORIZATION_FAILED')) = (authorization_ref IS NULL)
);
