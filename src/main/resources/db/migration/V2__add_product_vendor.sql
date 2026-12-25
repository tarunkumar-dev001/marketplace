ALTER TABLE products
    ADD COLUMN vendor_id BIGINT NULL,
    ADD CONSTRAINT fk_products_vendor
        FOREIGN KEY (vendor_id) REFERENCES users (id)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT;

CREATE INDEX idx_products_vendor_id ON products (vendor_id);
