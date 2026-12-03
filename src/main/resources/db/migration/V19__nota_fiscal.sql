ALTER TABLE orders ADD COLUMN customer_document VARCHAR(255);
ALTER TABLE orders ADD COLUMN shipping_ibge_code VARCHAR(255);

CREATE TABLE nota_fiscal_sequence (
    serie        INTEGER NOT NULL,
    next_number  INTEGER NOT NULL,
    PRIMARY KEY (serie)
);

CREATE TABLE nota_fiscal (
    id               VARCHAR(255) NOT NULL,
    order_id         VARCHAR(255) NOT NULL,
    numero           INTEGER NOT NULL,
    serie            INTEGER NOT NULL,
    chave_acesso     VARCHAR(255),
    protocolo        VARCHAR(255),
    status           VARCHAR(255) CHECK (status IN ('PENDENTE', 'AUTORIZADA', 'REJEITADA', 'CANCELADA')),
    motivo_rejeicao  VARCHAR(2000),
    xml_autorizado   TEXT,
    danfe_disponivel BOOLEAN NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMP(6) WITH TIME ZONE,
    PRIMARY KEY (id)
);

ALTER TABLE nota_fiscal ADD CONSTRAINT fk_nota_fiscal_order FOREIGN KEY (order_id) REFERENCES orders;
CREATE INDEX idx_nota_fiscal_order_id ON nota_fiscal (order_id);
