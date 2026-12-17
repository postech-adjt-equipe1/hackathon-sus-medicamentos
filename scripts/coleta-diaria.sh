#!/usr/bin/env bash
# Coleta diária standalone do estoque (padrão: as 8 cidades do projeto): grava um NDJSON por cidade/dia em data/coleta/.
# Uso: coleta-diaria.sh [codigo_ibge ...]
# Serve para acumular histórico desde o dia 1, independentemente do serviço estar no ar.
# Agende no cron:  0 3 * * *  /caminho/scripts/coleta-diaria.sh
set -euo pipefail
CIDADES=("$@")
[ ${#CIDADES[@]} -gt 0 ] || CIDADES=(150140 270430 431490 130260 261160 240810 420910 355410)
coletar() {
MUNICIPIO="$1"
DIR="$(cd "$(dirname "$0")/.." && pwd)/data/coleta"
HOJE="$(date +%F)"
BASE="https://apidadosabertos.saude.gov.br/daf/estoque-medicamentos-bnafar-horus"
mkdir -p "$DIR"
OUT="$DIR/estoque-${MUNICIPIO}-${HOJE}.ndjson"
TMP="$(mktemp)"
: > "$TMP"
OFFSET=0
while :; do
  PAGINA="$(curl -fsS --retry 5 --retry-delay 3 --retry-all-errors -m 90 "${BASE}?codigo_municipio=${MUNICIPIO}&limit=1000&offset=${OFFSET}")"
  N="$(printf '%s' "$PAGINA" | python3 -c 'import sys,json
d=json.load(sys.stdin)["parametros"]
for r in d: print(json.dumps(r,ensure_ascii=False))
sys.stderr.write(str(len(d)))' 2>"$TMP.n" >> "$TMP")"
  COUNT="$(cat "$TMP.n")"
  [ "$COUNT" -lt 1000 ] && break
  OFFSET=$((OFFSET + 1000))
done
rm -f "$TMP.n"
[ -s "$TMP" ] || { echo "coleta vazia; não sobrescrevendo" >&2; rm -f "$TMP"; exit 1; }
mv "$TMP" "$OUT"
echo "OK: $(wc -l < "$OUT") linhas em $OUT"
}
for m in "${CIDADES[@]}"; do coletar "$m" || echo "FALHOU: $m" >&2; done
