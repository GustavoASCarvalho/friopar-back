CREATE TABLE admin_users (
    email      TEXT PRIMARY KEY,
    name       TEXT,
    added_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO admin_users (email, name) VALUES
    ('gustavoalexandrescarvalho@gmail.com', 'Gustavo Alexandre');
