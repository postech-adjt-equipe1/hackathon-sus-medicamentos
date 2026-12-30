#!/usr/bin/env python3
"""Gera ingestao-service/src/main/resources/db/seed/R__seed_snapshot_real.sql a partir da API real do governo.
Uso: python3 scripts/gerar-seed.py [codigo_ibge ...]   (padrão: as 8 cidades do projeto)
Para o repositório não explodir (Taubaté tem ~70 mil itens), o seed é uma AMOSTRA de até MAX_LINHAS por cidade;
a carga completa vem da ingestão diária.
O seed é uma migration repetível (idempotente), carregada só quando FLYWAY_LOCATIONS inclui classpath:db/seed.
"""
import json, re, sys, time, unicodedata, urllib.request
from collections import OrderedDict
from datetime import date
from pathlib import Path

MUNS = [int(a) for a in sys.argv[1:]] or [150140,270430,431490,130260,261160,240810,420910,355410]
MAX_LINHAS = 300
BASE = "https://apidadosabertos.saude.gov.br"
OUT = Path(__file__).resolve().parent.parent / "ingestao-service/src/main/resources/db/seed/R__seed_snapshot_real.sql"


def get(path):
    for t in range(5):
        try:
            return json.load(urllib.request.urlopen(f"{BASE}{path}", timeout=90))
        except Exception as e:
            print("retry", e, file=sys.stderr); time.sleep(2 ** t)
    raise SystemExit("API indisponível")


def q(v):
    if v is None or v == "":
        return "NULL"
    if isinstance(v, (int, float)):
        return repr(v)
    return "'" + str(v).replace("'", "''") + "'"


def norm(t):
    t = unicodedata.normalize("NFD", t or "")
    return re.sub(r"\s+", " ", "".join(c for c in t if unicodedata.category(c) != "Mn").lower()).strip()


def base(c):
    m = re.match(r"^BR(\d{7})(?!\d)", c or "")
    return str(int(m.group(1))) if m else None


rows = []
for MUN in MUNS:
    # a API limita o tamanho da página: avança pelo tamanho recebido; só precisamos de uma amostra
    amostra = []
    off = 0
    while len(amostra) < MAX_LINHAS:
        p = get(f"/daf/estoque-medicamentos-bnafar-horus?codigo_municipio={MUN}&limit=1000&offset={off}")["parametros"]
        if not p:
            break
        amostra += p
        off += len(p)
    rows += amostra[:MAX_LINHAS]

facs, meds, snap = OrderedDict(), OrderedDict(), OrderedDict()
for r in rows:
    if r.get("codigo_cnes") is None or not r.get("codigo_catmat"):
        continue
    facs[r["codigo_cnes"]] = r
    meds[r["codigo_catmat"]] = (r.get("descricao_produto") or r["codigo_catmat"]).strip()
    k = (r["codigo_cnes"], r["codigo_catmat"], (r.get("numero_lote") or "").strip())
    prev = snap.get(k)
    snap[k] = (prev[0] if prev else 0) + (r.get("quantidade_estoque") or 0), r

hoje = date.today().isoformat()
L = [f"-- Seed gerado de dados reais (BNAFAR/HÓRUS) municípios {MUNS} em {hoje} por scripts/gerar-seed.py", ""]
for c, r in facs.items():
    nome = r.get("nome_fantasia") or r.get("razao_social") or f"CNES {c}"
    L.append("INSERT INTO estabelecimento (codigo_cnes,nome,razao_social,codigo_uf,codigo_municipio,municipio,uf,cep,logradouro,numero,bairro,telefone,email,latitude,longitude) VALUES "
             f"({c},{q(nome)},{q(r.get('razao_social'))},{q(r.get('codigo_uf'))},{q(r.get('codigo_municipio'))},{q(r.get('municipio'))},{q(r.get('uf'))},{q(r.get('cep'))},{q(r.get('logradouro'))},{q(r.get('numero_endereco'))},{q(r.get('bairro'))},{q(r.get('telefone'))},{q(r.get('email'))},{q(r.get('latitude'))},{q(r.get('longitude'))}) ON CONFLICT (codigo_cnes) DO NOTHING;")
for c, d in meds.items():
    L.append(f"INSERT INTO medicamento (codigo_catmat,catmat_base,descricao,descricao_normalizada) VALUES ({q(c)},{q(base(c))},{q(d)},{q(norm(d))}) ON CONFLICT (codigo_catmat) DO NOTHING;")
for (cnes, cat, lote), (qtd, r) in snap.items():
    val = (r.get("data_validade") or "")[:10] or None
    pos = (r.get("data_posicao_estoque") or "")[:10] or None
    L.append("INSERT INTO estoque_snapshot (data_coleta,data_posicao_estoque,codigo_cnes,codigo_catmat,numero_lote,quantidade,data_validade,sigla_programa,sistema_origem) VALUES "
             f"({q(hoje)},{q(pos)},{cnes},{q(cat)},{q(lote)},{qtd},{q(val)},{q(r.get('sigla_programa_saude'))},{q(r.get('sigla_sistema_origem'))}) ON CONFLICT DO NOTHING;")
OUT.write_text("\n".join(L) + "\n", encoding="utf-8")
print(f"{len(facs)} unidades, {len(meds)} medicamentos, {len(snap)} lotes -> {OUT}")
