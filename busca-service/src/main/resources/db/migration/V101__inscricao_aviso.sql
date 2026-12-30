CREATE TABLE inscricao_aviso (
    id               BIGSERIAL PRIMARY KEY,
    chat_id          BIGINT NOT NULL,
    medicamento      TEXT NOT NULL,
    codigo_municipio INT,
    latitude         DOUBLE PRECISION,
    longitude        DOUBLE PRECISION,
    criada_em        TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX uq_inscricao_aviso ON inscricao_aviso (chat_id, lower(medicamento));
