CREATE TABLE conversa (
    chat_id       BIGINT PRIMARY KEY,
    medicamento   TEXT,
    cep           VARCHAR(8),
    atualizada_em TIMESTAMPTZ NOT NULL DEFAULT now()
);
