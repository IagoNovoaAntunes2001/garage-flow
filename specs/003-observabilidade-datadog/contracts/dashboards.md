# Contrato de dashboards: Observabilidade Datadog

**Data**: 2026-12-03
**Fonte**: [spec.md](../spec.md), [data-model.md](../data-model.md)

## Dashboard operacional — `Garage Flow — Operação`

Público: operação técnica e demonstração da fase. Deve identificar ambiente, serviço, versão e período.

Widgets mínimos:

| Área | Pergunta respondida | Sinais |
| --- | --- | --- |
| API | a API está recebendo tráfego e respondendo bem? | requisições/s, taxa de erro, p50/p95 de latência por rota |
| Saúde | a aplicação está disponível? | pods prontos, readiness, restarts, uptime, ausência de dados |
| Capacidade | há saturação? | CPU/memória usada versus solicitada/limite, réplicas e HPA |
| Banco | o RDS apresenta gargalo? | CPU, memória/armazenamento, conexões; pendência explícita se AWS integration não estiver ativa |
| Borda | a entrada está saudável? | API Gateway requests/erros/latência e Lambda errors/duration quando disponíveis |

## Dashboard de negócio — `Garage Flow — Ordens de serviço`

Público: equipe técnica, avaliação e acompanhamento operacional.

Widgets mínimos:

| Área | Pergunta respondida | Sinais |
| --- | --- | --- |
| Volume | quantas OS são criadas por dia? | `garage_flow_service_orders_total` agregado por dia |
| Ciclo | quanto tempo as OS permanecem por situação? | média/p95 de `garage_flow_service_order_status_duration_seconds` para `IN_DIAGNOSIS`, `IN_EXECUTION`, `FINISHED` |
| Fluxo | para onde as OS estão transicionando? | `garage_flow_service_order_status_transitions_total` por `from_status`/`to_status` |
| Integrações | há falhas de processamento? | erros de integração, decisões externas rejeitadas, notificações falhas por categoria |

## Regras de construção

- Todos os widgets filtram por `service`, `env` e, quando disponível, `version`.
- Nenhum widget usa ID de OS, correlation ID ou dados pessoais como dimensão.
- O período padrão deve ser adequado à demonstração (por exemplo, últimas 24 horas), com possibilidade de alteração.
- Definições exportadas ou codificadas devem ficar em `observability/datadog/`; IDs reais e links não secretos podem ser documentados após validação.
- Métricas ausentes por indisponibilidade de integração devem aparecer como pendência documentada, não como erro silencioso.
