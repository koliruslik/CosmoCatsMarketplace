--liquibase formatted sql
--changeset cosmocats:002
ALTER TABLE category ADD CONSTRAINT uq_category_name UNIQUE (category_name);
ALTER TABLE product ADD CONSTRAINT uq_product_category_name UNIQUE (category_id, product_name);
CREATE INDEX idx_product_name ON product(product_name);
CREATE INDEX idx_order_item_order ON order_item(order_id);
CREATE INDEX idx_order_item_product ON order_item(product_id);
