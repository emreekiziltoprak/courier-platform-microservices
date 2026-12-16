create table delivery (
    id              uuid             primary key,
    order_id        uuid             not null unique,
    courier_id      uuid             not null,
    status          varchar(30)      not null,
    pickup_lat      double precision not null,
    pickup_lon      double precision not null,
    dropoff_lat     double precision not null,
    dropoff_lon     double precision not null,
    picked_up_at    timestamptz,
    delivered_at    timestamptz,
    version         bigint           not null default 0,
    created_at      timestamptz      not null,
    updated_at      timestamptz      not null
);
