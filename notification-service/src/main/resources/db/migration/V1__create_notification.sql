create table notification (
    id          uuid         primary key,
    message_id  uuid         not null unique,
    order_id    uuid         not null,
    type        varchar(30)  not null,
    sent_at     timestamptz  not null
);
