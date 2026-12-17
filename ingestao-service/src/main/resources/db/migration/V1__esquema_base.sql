CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE EXTENSION IF NOT EXISTS unaccent;

-- unaccent não é IMMUTABLE; wrapper necessário para uso em índices
CREATE OR REPLACE FUNCTION f_unaccent(text) RETURNS text
    LANGUAGE sql IMMUTABLE PARALLEL SAFE STRICT AS
$$ SELECT public.unaccent('public.unaccent', $1) $$;

CREATE TABLE estabelecimento (
    codigo_cnes      BIGINT PRIMARY KEY,
    nome             TEXT NOT NULL,
    razao_social     TEXT,
    codigo_uf        INT,
    codigo_municipio INT NOT NULL,
    municipio        TEXT,
    uf               CHAR(2),
    cep              VARCHAR(8),
    logradouro       TEXT,
    numero           TEXT,
    bairro           TEXT,
    telefone         TEXT,
    email            TEXT,
    latitude         DOUBLE PRECISION,
    longitude        DOUBLE PRECISION,
    atualizado_em    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_estabelecimento_municipio ON estabelecimento (codigo_municipio);

CREATE TABLE medicamento (
    codigo_catmat         VARCHAR(40) PRIMARY KEY,   -- ex.: BR0266863U0062INAT
    catmat_base           VARCHAR(10),               -- ex.: 266863 (sem zeros à esquerda); NULL se o código não é reconhecível
    descricao             TEXT NOT NULL,
    descricao_normalizada TEXT NOT NULL,             -- minúscula, sem acento
    atualizado_em         TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_medicamento_catmat_base ON medicamento (catmat_base);
CREATE INDEX ix_medicamento_descricao_trgm ON medicamento USING gin (descricao_normalizada gin_trgm_ops);

-- "Foto diária": uma linha por (data da coleta, unidade, medicamento, lote)
CREATE TABLE estoque_snapshot (
    id                   BIGSERIAL PRIMARY KEY,
    data_coleta          DATE NOT NULL,
    data_posicao_estoque DATE,                       -- data informada pela fonte
    codigo_cnes          BIGINT NOT NULL REFERENCES estabelecimento (codigo_cnes),
    codigo_catmat        VARCHAR(40) NOT NULL REFERENCES medicamento (codigo_catmat),
    numero_lote          VARCHAR(80) NOT NULL DEFAULT '',
    quantidade           NUMERIC(18, 2) NOT NULL,
    data_validade        DATE,
    sigla_programa       VARCHAR(20),
    sistema_origem       VARCHAR(20),
    CONSTRAINT uq_snapshot UNIQUE (data_coleta, codigo_cnes, codigo_catmat, numero_lote)
);
CREATE INDEX ix_snapshot_item ON estoque_snapshot (codigo_cnes, codigo_catmat, data_coleta DESC);
CREATE INDEX ix_snapshot_validade ON estoque_snapshot (data_coleta, data_validade);

-- Última foto de cada unidade (estoque "atual")
CREATE VIEW estoque_atual AS
SELECT s.*
FROM estoque_snapshot s
JOIN (SELECT codigo_cnes, max(data_coleta) AS data_coleta
      FROM estoque_snapshot GROUP BY codigo_cnes) u
  ON u.codigo_cnes = s.codigo_cnes AND u.data_coleta = s.data_coleta;

CREATE TABLE preco_bps (
    catmat_base     VARCHAR(10) PRIMARY KEY,
    mediana         NUMERIC(14, 4) NOT NULL,
    amostras        INT NOT NULL,
    periodo_inicio  DATE NOT NULL,
    periodo_fim     DATE NOT NULL,
    atualizado_em   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE regiao_saude (
    codigo_municipio INT PRIMARY KEY,
    municipio        TEXT NOT NULL,
    uf               CHAR(2),
    codigo_regiao    VARCHAR(10) NOT NULL,
    regiao_saude     TEXT NOT NULL,
    codigo_macro     VARCHAR(10),
    macrorregiao     TEXT
);
CREATE INDEX ix_regiao_codigo ON regiao_saude (codigo_regiao);

CREATE TABLE ingestao_execucao (
    id               BIGSERIAL PRIMARY KEY,
    tipo             VARCHAR(20) NOT NULL,           -- ESTOQUE | PRECOS | REGIOES
    codigo_municipio INT,
    iniciado_em      TIMESTAMPTZ NOT NULL DEFAULT now(),
    finalizado_em    TIMESTAMPTZ,
    status           VARCHAR(12) NOT NULL,           -- EXECUTANDO | SUCESSO | FALHA
    registros        INT NOT NULL DEFAULT 0,
    eventos          INT NOT NULL DEFAULT 0,
    erro             TEXT
);
CREATE INDEX ix_execucao_tipo ON ingestao_execucao (tipo, iniciado_em DESC);
