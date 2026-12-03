ALTER TABLE orders ADD COLUMN mp_preference_id VARCHAR(255);
ALTER TABLE orders ADD COLUMN mp_payment_id VARCHAR(255);

CREATE TABLE customers (
    email      VARCHAR(255) NOT NULL,
    name       VARCHAR(255),
    phone      VARCHAR(255),
    created_at TIMESTAMP(6) WITH TIME ZONE,
    updated_at TIMESTAMP(6) WITH TIME ZONE,
    PRIMARY KEY (email)
);
