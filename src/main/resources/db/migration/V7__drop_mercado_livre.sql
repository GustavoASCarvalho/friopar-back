ALTER TABLE products ADD COLUMN hidden BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE products ADD COLUMN featured BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE products ADD COLUMN featured_order INTEGER;
ALTER TABLE products ADD COLUMN note VARCHAR(255);

ALTER TABLE products_aud ADD COLUMN hidden BOOLEAN;
ALTER TABLE products_aud ADD COLUMN featured BOOLEAN;
ALTER TABLE products_aud ADD COLUMN featured_order INTEGER;
ALTER TABLE products_aud ADD COLUMN note VARCHAR(255);

UPDATE products p SET
    hidden = COALESCE(o.hidden, FALSE),
    featured = COALESCE(o.featured, FALSE),
    featured_order = o.featured_order,
    note = o.note
FROM product_overrides o
WHERE o.product_id = p.id;

ALTER TABLE products ALTER COLUMN hidden DROP DEFAULT;
ALTER TABLE products ALTER COLUMN featured DROP DEFAULT;

DROP TABLE product_overrides_aud;
DROP TABLE product_overrides;
DROP TABLE category_overrides_aud;
DROP TABLE category_overrides;
DROP TABLE sync_log;
