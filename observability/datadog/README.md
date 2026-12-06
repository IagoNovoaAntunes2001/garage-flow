# Observabilidade Datadog — convenções do Garage Flow

Este diretório versiona os artefatos de observabilidade do projeto (dashboards, monitores e
definições relacionadas) de forma reproduzível. Ele **nunca** contém chaves ou segredos.

## Regra número um: sem chaves no repositório

- Chaves de API/aplicação Datadog **nunca** são commitadas, em nenhum arquivo, exemplo ou histórico.
- Chaves chegam ao cluster por segredo criado fora do versionamento (ver `docs/operations/datadog-agent-install.md` quando disponível) e à automação por variáveis de ambiente locais ou segredos do GitHub/AWS.
- `k8s/datadog/secret.example.yaml` (quando criado) documenta somente os **nomes** das chaves esperadas.

## Tags e dimensões obrigatórias

Toda telemetria do projeto (métricas, logs, traces, dashboards e monitores) usa no mínimo:

| Tag | Valor |
| --- | --- |
| `service` | `garage-flow` (aplicação); functions futuras usam `garage-flow-auth`/`garage-flow-notifications` |
| `project` | `garage-flow` |
| `env` | um de `local`, `ci`, `homologacao`, `producao` — nunca misturar validação com produção |
| `version` | commit SHA, tag de imagem ou versão de release — **nunca `latest`** como identificação final |

Em Kubernetes, as unified service tags seguem o padrão oficial:

```yaml
tags.datadoghq.com/env: "homologacao"     # ou producao
tags.datadoghq.com/service: "garage-flow"
tags.datadoghq.com/version: "<commit-sha-ou-tag>"
```

## Segregação da conta compartilhada

A organização Datadog atual (`dossiverde`, site `datadoghq.com`) é compartilhada com outro produto.
Regras inegociáveis (detalhes em `docs/operations/datadog-account.md`):

- dashboards e monitores do projeto usam prefixo **`Garage Flow —`** no título;
- **nada** do DossiVerde (dashboards, monitores, índices, pipelines, tags) pode ser criado, alterado ou apagado por este projeto;
- toda consulta de métricas/logs/traces filtra `service:garage-flow` (e `env`/`version` quando aplicável).

## Nomes lógicos de métricas

Contrato completo em `specs/003-observabilidade-datadog/contracts/telemetry.md`. Resumo:

| Métrica Prometheus | Uso |
| --- | --- |
| `garage_flow_service_orders_total` | OS criadas com sucesso |
| `garage_flow_service_order_status_transitions_total` (`from_status`, `to_status`) | transições confirmadas |
| `garage_flow_service_order_status_duration_seconds` (`status`) | tempo por etapa do ciclo |
| `garage_flow_service_order_external_decisions_total` (`decision`, `result`) | decisões externas classificadas |
| `garage_flow_status_notifications_sent_total` | notificações enviadas |
| `garage_flow_status_notifications_failed_total` (`error_type`) | falhas de notificação por categoria |
| `garage_flow_integration_errors_total` (`integration`, `error_type`) | falhas de integração |

`garage_flow_service_orders_total` substitui o nome inicialmente planejado com `_created_total`:
`_created` é reservado pelo modelo Prometheus/OpenMetrics e não deve ser usado como sufixo do nome base.

Na configuração OpenMetrics do Agent 7.32+, counters são declarados **sem** o sufixo `_total`
(exemplo: `garage_flow_service_orders`), embora o endpoint Prometheus continue expondo
`garage_flow_service_orders_total`. O manifest renomeia as métricas customizadas para nomes curtos
no namespace `garage_flow` — por exemplo, `garage_flow.service_orders.count` — para evitar duplicação
`garage_flow.garage_flow_*` nas consultas. Esses nomes foram confirmados na validação autorizada de T029 em 2026-12-03/04; dashboards versionados usam essa convenção e divergências futuras devem ser registradas.

### Cardinalidade — proibido como label de métrica

`orderId`, `notificationId`, `correlationId`, CPF/CNPJ/documento, placa, e-mail, usuário, IP ou
qualquer identificador de entidade. Labels de erro são enums internos controlados — novos valores
exigem revisão deste contrato e do documento de custos/cardinalidade.

## Artefatos versionados previstos

| Arquivo | Conteúdo | Origem |
| --- | --- | --- |
| `k8s/datadog/values.yaml` | configuração mínima do Datadog Agent sem segredos | T023 da spec 003 |
| `k8s/datadog/secret.example.yaml` | nomes de chaves esperadas no secret externo, somente placeholders | T024 da spec 003 |
| `docs/operations/datadog-agent-install.md` | instalação/remoção autorizadas, permissões cluster-wide e versões fixadas | T024–T026 da spec 003 |
| `dashboard-operacao.json` | dashboard `Garage Flow — Operação` | T030 da spec 003 |
| `dashboard-ordens-servico.json` | dashboard `Garage Flow — Ordens de serviço` | T031 da spec 003 |
| `monitors.json` | monitores obrigatórios do contrato de alertas | T035 da spec 003 |

A aplicação real desses artefatos na conta ocorre somente após autorização explícita, com
credenciais externas, e é registrada em `docs/operations/observability-validation.md`.
