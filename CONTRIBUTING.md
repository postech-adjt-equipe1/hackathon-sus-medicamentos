# Como contribuir

## Estrutura de pastas
- Um módulo Maven por serviço na raiz (`ingestao-service/`, depois `busca-service/`, `estoque-service/`, ...), pacote base `br.gov.sus.medicamentos.<servico>`.
- Contratos de eventos compartilhados só em `common-events/`.
- Migrations Flyway em `<servico>/src/main/resources/db/migration` (`V<n>__descricao.sql`). Para evitar colisão de número,
  use faixas: ingestão V1–V99, busca V100–V199, estoque V200–V299, remanejamento V300–V399.
- Scripts em `scripts/`, documentação em `docs/`.

## Branches e PRs
- `main` é protegida na prática: sem commit direto; sempre PR com `mvn verify` verde.
- Nome da branch: `feat/<bloco>-<assunto>`, `fix/<assunto>` ou `docs/<assunto>` (ex.: `feat/busca-por-cep`).
- Commits curtos, no imperativo, em português. PRs pequenos; quem começa o próximo bloco revisa os PRs do bloco anterior.
- Cada bloco termina com: código na `main`, testes passando, Swagger do serviço e nota no README (pronto / pendente).

## Banco compartilhado e Flyway
Todos os serviços usam o mesmo PostgreSQL (`sus`). Para um serviço não quebrar a validação do outro, **cada serviço usa a sua
tabela de histórico**. No `application.yml` do novo serviço:

```yaml
spring.flyway:
  table: flyway_<servico>        # ex.: flyway_busca
  baseline-on-migrate: true      # o schema já tem as tabelas da ingestão
  baseline-version: 0
```

As tabelas base (`estabelecimento`, `medicamento`, `estoque_snapshot`, ...) pertencem ao `ingestao-service`: os demais só leem
(ou criam as suas próprias, com migrations nas faixas acima). No Compose, use `depends_on: ingestao-service` para o schema existir.
