ALTER TABLE customers
    ADD COLUMN stripe_customer_id VARCHAR(255) NULL UNIQUE,
    ADD UNIQUE INDEX uk_customers_stripe_customer_id (stripe_customer_id);