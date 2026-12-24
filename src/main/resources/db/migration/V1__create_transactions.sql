Create table transactions(
    id BIGSERIAL  not null primary key,
    transaction_id varchar(64) unique not null,
    customer_id varchar(64)  not null,
    card_last4 varchar(4) not null,
    merchant_name varchar(300) not null,
    amount NUMERIC(19,2) not null,
    currency varchar(3),
    merchant_lat DOUBLE PRECISION not null,
    merchant_lon DOUBLE PRECISION not null,
    occurred_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ not null
);