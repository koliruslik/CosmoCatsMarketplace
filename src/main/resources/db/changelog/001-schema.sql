--liquibase formatted sql
--changeset cosmocats:001
CREATE SEQUENCE category_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE product_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE order_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE order_item_seq START WITH 1 INCREMENT BY 1;
CREATE TABLE category (
    id BIGINT PRIMARY KEY DEFAULT nextval('category_seq'),
    category_name VARCHAR(255) NOT NULL
);
CREATE TABLE product (
    id BIGINT PRIMARY KEY DEFAULT nextval('product_seq'),
    product_name VARCHAR(255) NOT NULL,
    price NUMERIC(19,2) NOT NULL CHECK (price > 0),
    category_id BIGINT NOT NULL REFERENCES category(id)
);
CREATE TABLE customer_order (
    id BIGINT PRIMARY KEY DEFAULT nextval('order_seq'),
    status VARCHAR(20) NOT NULL CHECK (status IN ('CREATED', 'PAID', 'CANCELLED')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE TABLE order_item (
    id BIGINT PRIMARY KEY DEFAULT nextval('order_item_seq'),
    order_id BIGINT NOT NULL REFERENCES customer_order(id) ON DELETE CASCADE,
    product_id BIGINT NOT NULL REFERENCES product(id),
    product_name VARCHAR(255) NOT NULL,
    unit_price NUMERIC(19,2) NOT NULL CHECK (unit_price > 0),
    quantity INTEGER NOT NULL CHECK (quantity > 0)
);
