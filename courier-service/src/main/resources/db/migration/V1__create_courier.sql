create table courier (
    id uuid primary key,
    courier_name                varchar(255) not null,
    courier_surname             varchar(255) not null,
    status              varchar(30) not null default 'OFFLINE',
    vehicle_type        varchar(30) not null,
    phone_number        varchar(255) not null unique,
    order_id            uuid,
    current_lat         double precision not null default 0.0,
    current_lon         double precision not null default 0.0,
    location_updated_at timestamptz not null,
    created_at          timestamptz not null,
    updated_at          timestamptz not null,
    speed               double precision not null default 0.0,
    bearing         double precision not null default 0.0,
    version bigint not null default 0
);