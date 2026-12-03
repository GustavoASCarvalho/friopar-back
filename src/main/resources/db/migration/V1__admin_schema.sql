CREATE TABLE product_overrides (
    product_id     TEXT PRIMARY KEY,
    hidden         BOOLEAN NOT NULL DEFAULT FALSE,
    featured       BOOLEAN NOT NULL DEFAULT FALSE,
    featured_order INTEGER,
    note           TEXT,
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE category_overrides (
    ml_category_id TEXT PRIMARY KEY,
    display_name   TEXT NOT NULL,
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE site_settings (
    key        TEXT PRIMARY KEY,
    value      TEXT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE sync_log (
    id            BIGSERIAL PRIMARY KEY,
    synced_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    product_count INTEGER,
    success       BOOLEAN NOT NULL,
    error_message TEXT
);
