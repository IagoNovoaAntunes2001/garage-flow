# Modelo relacional e justificativa do banco (T063)

Diagrama: [`er-diagram.md`](er-diagram.md). Esquema versionado por Flyway (`V1`–`V4`).

## Por que PostgreSQL (RDS)

- O domínio é transacional e relacional: OS, orçamento, aprovação e baixa de estoque precisam ser atômicos (ACID).
- Integridade declarativa: FKs `ON DELETE RESTRICT`, `UNIQUE` e `CHECK` impõem regras no banco, além da aplicação.
- Tipos adequados: `NUMERIC(19,2)` para dinheiro, `TIMESTAMPTZ` para datas, `UUID` como identificador.
- Concorrência: lock otimista (`version`) e lock de linha no estoque (ordem ascendente de ID, sem deadlock).
- Maturidade, RDS gerenciado (backup, criptografia, Secrets Manager) e Testcontainers para testes reais.
- NoSQL foi descartado: não há acesso por chave dominante nem esquema flexível; haveria perda de joins e constraints.

## Relacionamentos

| Relação | Cardinalidade | Regra |
| --- | --- | --- |
| customers -> vehicles | 1:N | veículo tem um dono; placa única global |
| customers/vehicles -> service_orders | 1:N | OS referencia ambos (RESTRICT) |
| service_orders -> service_order_items | 1:N | itens com snapshot de descrição e preço |
| service_orders -> quotations | 1:N | versões numeradas; único (OS, versão) |
| quotations -> quotation_lines | 1:N | `line_total = unit_price * quantity`; `total = subtotais` |
| quotations -> approvals | 1:0..1 | uma decisão por orçamento |
| service_orders -> service_order_status_history | 1:N | trilha auditável de transições |
| status_history -> status_notifications | 1:0..1 | outbox por transição (`history_id` único) |
| inventory_items -> inventory_movements | 1:N | trilha append-only; saldo nunca negativo |
| administrators -> administrator_roles | 1:N | papel `ADMIN` |

## Decisões de modelagem

- **Snapshots desnormalizados**: OS e orçamento guardam nome, placa, preço e descrição da época; `source_id` não é FK para
  `catalog_services`/`inventory_items`. Orçamentos antigos permanecem corretos quando o catálogo muda.
- **Desativação em vez de exclusão**: `active=false` preserva histórico (FKs RESTRICT impedem remoção).
- **CPF/CNPJ**: só dígitos, único, com `CHECK` de tamanho por tipo; a OS guarda apenas versão mascarada.
- **Tracking**: só o hash do token é armazenado (`tracking_token_hash`).
- **Outbox e idempotência**: `status_notifications` (lease/tentativas) e `external_decision_receipts` (`event_id`, `payload_hash`).

## Ajustes da fase 3

- `V2`: `external_decision_receipts` (decisões externas idempotentes).
- `V3`/`V4`: `status_notifications` e campos de publicação em fila para as notificações serverless.
- A function de login acessa o banco com credencial **somente leitura** restrita a `customers` (`id`, `document_type`,
  `document_value`, `active`). Credenciais por ambiente ficam no Secrets Manager, bancos lógicos separados por ambiente.
- Single-AZ, `db.t4g.micro` e backup de 1 dia são escolhas de custo da homologação (T049/T050).
