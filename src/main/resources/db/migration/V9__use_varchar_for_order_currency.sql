ALTER TABLE customer_orders
    ALTER COLUMN currency TYPE VARCHAR(3)
    USING currency::text;
