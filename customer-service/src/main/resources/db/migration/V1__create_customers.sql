Create table customers(
    id BIGSERIAL  not null primary key,
    customer_id varchar(64)  unique not null,
    first_name varchar(300) not null,
    last_name varchar(300) not null,
    email varchar(254) not null unique,
    created_at TIMESTAMPTZ not null
);