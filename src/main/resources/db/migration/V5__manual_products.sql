CREATE TABLE products (
    id             VARCHAR(255) NOT NULL,
    code           VARCHAR(255),
    name           VARCHAR(255),
    brand          VARCHAR(255),
    specs          VARCHAR(255),
    price          NUMERIC(38,2),
    old_price      NUMERIC(38,2),
    in_stock       BOOLEAN,
    stock_quantity INTEGER,
    image_url      VARCHAR(255),
    category_name  VARCHAR(255),
    created_at     TIMESTAMP(6) WITH TIME ZONE,
    updated_at     TIMESTAMP(6) WITH TIME ZONE,
    PRIMARY KEY (id)
);

CREATE TABLE products_aud (
    id             VARCHAR(255) NOT NULL,
    rev            INTEGER NOT NULL,
    revtype        SMALLINT,
    code           VARCHAR(255),
    name           VARCHAR(255),
    brand          VARCHAR(255),
    specs          VARCHAR(255),
    price          NUMERIC(38,2),
    old_price      NUMERIC(38,2),
    in_stock       BOOLEAN,
    stock_quantity INTEGER,
    image_url      VARCHAR(255),
    category_name  VARCHAR(255),
    created_at     TIMESTAMP(6) WITH TIME ZONE,
    updated_at     TIMESTAMP(6) WITH TIME ZONE,
    PRIMARY KEY (rev, id)
);

ALTER TABLE products_aud ADD CONSTRAINT fk_products_aud_rev FOREIGN KEY (rev) REFERENCES revinfo;
