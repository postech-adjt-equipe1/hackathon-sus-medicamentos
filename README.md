# Plataforma de Acesso a Medicamentos do SUS

Hackathon FIAP – Fase 5. Monorepo Maven multi-módulo (Java 17, Spring Boot 3.3).

| Módulo | Responsável | Estado |
|---|---|---|
| `common-events` | Igor | pronto: contratos `EstoqueAtualizado` e `ItemVoltouAoEstoque` |
| `ingestao-service` | Igor | pronto: coleta diária dos dados abertos do governo |
| `busca-service` / bot Telegram | Luciano | em andamento: pronto: busca por nome e CEP, bot e "me avise" |
| `estoque-service` (gestor) | Fernanda | a fazer (27/12–05/01) |
| `remanejamento-service`, gateway | Caio | a fazer (06–13/01) |

## Como rodar

```bash
docker compose up --build
```

Sobe PostgreSQL 16, Redis 7, RabbitMQ 3, o `ingestao-service` e o `busca-service`.

- Swagger: http://localhost:8081/swagger-ui.html (ingestão) e http://localhost:8082/swagger-ui.html (busca)
- Saúde (inclui monitoramento da coleta): http://localhost:8081/actuator/health
- RabbitMQ: http://localhost:15672 (`sus` / `sus`)
- PostgreSQL: `localhost:5432`, banco/usuário/senha `sus`

Na primeira subida o banco já nasce com uma **amostra real** das 8 cidades do projeto (seed) e a ingestão roda
sozinha se ainda não houve coleta com sucesso no dia. Depois, roda todo dia às 03:00 (`INGESTAO_CRON`).
Municípios coletados: `INGESTAO_MUNICIPIOS` (códigos IBGE de 6 dígitos, separados por vírgula). Padrão — as 8 cidades do projeto:

| Cidade | IBGE | Cidade | IBGE |
|---|---|---|---|
| Belém (PA) | 150140 | Recife (PE) | 261160 |
| Maceió (AL) | 270430 | Natal (RN) | 240810 |
| Porto Alegre (RS) | 431490 | Joinville (SC) | 420910 |
| Manaus (AM) | 130260 | Taubaté (SP) | 355410 |

Build e testes (os de integração usam Testcontainers, então precisam de Docker): `mvn verify`

## Bloco 2 (Luciano) — pronto

- **Busca**: `GET /api/v1/busca?medicamento=amoxicilna&cep=90040-010` devolve até 10 unidades com saldo não vencido, no
  município do CEP ou a até 50 km, da mais próxima para a mais distante. Unidades sem coordenada vão para o fim.
- **Distância aproximada**: a BrasilAPI costuma devolver o centro da cidade, não a rua. Com 3 ou mais unidades na mesma
  região do CEP (5 primeiros dígitos), a posição usada é a mediana delas. Em 686 unidades do CNES de Joinville, Natal e
  Maceió, isso baixou o erro mediano de 0,9 / 2,0 / 3,2 km para 0,5 / 0,7 / 1,1 km, nas regiões que atendem ao mínimo.
  O campo `origemDaPosicao` diz qual posição foi usada.
- **Arquitetura**: Clean Architecture. As dependências só apontam para dentro, e o `ArquiteturaTest` quebra o build se
  alguma camada interna usar Spring, banco ou uma camada externa.

| Pacote | Camada | Conteúdo |
|---|---|---|
| `entity` | Entidades | regras do negócio: validade do lote, raio de atendimento, distância, CEP válido |
| `usecase` | Casos de uso | `BuscarMedicamentoUseCase` e as interfaces dos gateways |
| `adapter` | Adaptadores | controller, gateways, presenter e as interfaces das origens de dados |
| `infrastructure` | Frameworks e drivers | REST, JDBC, BrasilAPI e configuração do Spring |

- **Cobertura**: `mvn verify` falha abaixo de 80% das linhas do `busca-service`.
- **Bot do Telegram**: responde a frases como "tem amoxicilina perto do centro?". Se faltar o CEP, ele pergunta, e lembra o
  CEP e o último medicamento nas próximas mensagens. Guarda só isso (tabela `conversa`) e os avisos; `/apagar` remove tudo.
  - Para ligar: crie o bot no [@BotFather](https://t.me/BotFather) e ponha `TELEGRAM_BOT_TOKEN=<token>` num arquivo `.env`
    na raiz (já ignorado pelo Git). Sem o token, a API sobe normalmente e o bot fica desligado.
  - Usa long polling, então não precisa de endereço público. Só uma instância por token pode rodar de cada vez.
- **"Me avise quando chegar"**: sem estoque, o bot mostra um botão que inscreve o paciente (ou `/avisar amoxicilina 90040-010`).
  Quando chega um `ItemVoltouAoEstoque`, avisa quem procura aquele medicamento no mesmo município ou a até 50 km da unidade
  e encerra a inscrição. Se o Telegram falhar, tenta 5 vezes e depois guarda a mensagem na fila `busca.item-voltou.dlq`.
- **Para a Fernanda**: publique `ItemVoltouAoEstoque` em `estoque.events` com a routing key `estoque.item-voltou`. Para testar
  antes disso, inscreva-se pelo bot e publique em http://localhost:15672 → Exchanges → `estoque.events` → Publish message, com a
  propriedade `content_type` = `application/json` e um CNES que exista em `estabelecimento`:

```json
{"eventId":"3f0c5c1e-6a53-4b52-9a53-0d6f0c0c1a11","ocorridoEm":"2027-01-03T12:00:00Z","codigoCnes":55468,"codigoMunicipio":240810,"codigoCatmat":"BR0271089U0041","descricaoProduto":"AMOXICILINA 500 MG CÁPSULA","quantidade":30}
```

- **Cache (Redis)**: a consulta ao CEP fica guardada por 1 dia e os lotes da busca por 10 minutos. Se o Redis cair, a busca
  continua funcionando direto no banco.
- **Pendente**: testar o "me avise" com o evento real do `estoque-service`.

## Passagem do bloco 1 (Igor) — o que está pronto

- **Base**: Maven multi-módulo, Docker Compose, CI (GitHub Actions: `mvn verify`), `.gitignore`.
- **Banco** (Flyway, `ingestao-service/src/main/resources/db/migration`): `pg_trgm` e `unaccent` habilitados.
  - `estabelecimento` (CNES + endereço + lat/lon), `medicamento` (com `descricao_normalizada` e índice GIN trigram),
    `estoque_snapshot` (**foto diária** por unidade/medicamento/lote), view `estoque_atual` (última foto de cada unidade),
    `preco_bps`, `regiao_saude` (5.570 municípios), `ingestao_execucao` (histórico de execuções).
  - Busca tolerante a erro (para o Luciano): `WHERE 'amoxicilna' <% descricao_normalizada` (`word_similarity`),
    normalizando a entrada com a mesma regra (minúscula, sem acento). `%` puro compara a string inteira e é fraco aqui.
- **Seed** com amostra real (até 300 lotes por cidade, 2.192 lotes no total — a carga completa, ~230 mil itens, vem da ingestão): `db/seed/R__seed_snapshot_real.sql`,
  carregado só quando `FLYWAY_LOCATIONS` inclui `classpath:db/seed` (o compose já inclui). Regerar: `python3 scripts/gerar-seed.py`.
- **Ingestão** (`ingestao-service`): estoque BNAFAR/HÓRUS e CNES por município, paginados, com **retry com backoff +
  circuit breaker (Resilience4j)**. Baixa tudo antes de gravar e grava numa transação: se a API cair, o histórico não é
  corrompido, a falha é registrada e a próxima execução tenta de novo. Reexecutar no mesmo dia é idempotente.
- **Preços BPS**: `CATMAT` do estoque (`BR0266863U0062INAT`) → código do BPS (`266863`); mediana do `precoUnitario`
  das compras dos últimos 12 meses. `GET /api/precos/{catmatBase}`. Itens sem compra no período ficam sem preço.
- **Regiões de saúde**: `GET /api/regioes/{codigoMunicipio}` lista os municípios da mesma região.
- **Eventos** (RabbitMQ, exchange `estoque.events`, tópico): `estoque.atualizado` publicado por (unidade, medicamento)
  que mudou desde a foto anterior (inclui lotes com flag `vencido` e saldo zerado quando o item some da fonte).
  `estoque.item-voltou` (`ItemVoltouAoEstoque`) é só contrato por enquanto — a Fernanda publica.
- **Lotes vencidos**: flag em cada lote do evento e `GET /api/estoque/lotes-vencidos?municipio=`.
- **Monitoramento**: `GET /api/ingestao/execucoes`, métrica `ingestao.execucoes{tipo,status}`, e `/actuator/health`
  fica `DOWN` se a última coleta falhou e não há sucesso há mais de 36 h. `POST /api/ingestao/executar` dispara manualmente.
- **Coleta standalone** `scripts/coleta-diaria.sh` (JSON por dia em `data/coleta/`) — opcional, para acumular histórico fora do serviço.

### Pendências / avisos

- Algumas unidades não têm latitude/longitude na fonte (1 de 10 no seed). A busca por distância (Luciano) deve tratar coordenada nula.

- **Preço BPS é por unidade de fornecimento do BPS**, que pode diferir da unidade do estoque (o sufixo `U0062` do código
  não é convertido). Para o valor em risco (Fernanda) é uma aproximação — vale registrar no relatório.
- Remanejamento **entre municípios da região de saúde** só terá dados onde houver mais de um município coletado na mesma
  região; as 8 cidades estão em regiões diferentes. O Caio pode incluir vizinhos em `INGESTAO_MUNICIPIOS`. Dentro do município funciona normalmente.
- A coleta completa das 8 cidades é demorada (muitas páginas de CNES e do BPS; Taubaté tem ~70 mil itens): leva vários minutos na primeira vez.
- Consumidores precisam declarar fila/binding em `estoque.events` (routing keys em `EventosTopologia`). Sem fila ligada,
  o RabbitMQ descarta as mensagens.
- Histórico de snapshots só existe a partir da primeira coleta (seed gerado em 15/12/2026); a previsão de falta (Fernanda)
  deve usar histórico simulado se faltar dado.
- A coleta de eventos roda no mesmo processo da ingestão; sem outbox. Se o RabbitMQ estiver fora, o dado é gravado,
  a execução fica `SUCESSO` com aviso em `erro`, e os eventos daquele dia não são reenviados.
