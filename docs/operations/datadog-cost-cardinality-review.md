# Revisão de custo e cardinalidade Datadog

**Data:** 2026-12-03
**Status em 2026-12-04:** revisão aplicada na validação kind/Datadog. O consumo observado foi registrado em `observability-validation.md` como ordem de grandeza em organização compartilhada; Plan & Usage/Billing continua sendo a fonte autoritativa antes de nova coleta contínua.

## Decisões de contenção já aplicadas

- Lista OpenMetrics fechada, sem wildcard irrestrito e com `max_returned_metrics=2000`.
- Endpoint de scraping somente na porta interna `8081`.
- Logs somente de containers explicitamente anotados; `containerCollectAll=false`.
- Process Agent, orchestrator explorer, live containers, container lifecycle, image metadata, Remote Configuration, CSPM/CWS e metrics provider desativados.
- Eventos Kubernetes filtrados para falhas relevantes de pods/nós.
- Nenhum ID de OS, notificação, correlation ID, documento, placa, e-mail, usuário ou IP é permitido como label de métrica.
- Dashboards/monitores usam prefixo `Garage Flow —`, `service:garage-flow`, `project:garage-flow` e `env` para segregar a organização compartilhada.

## Métricas customizadas aprovadas

| Prometheus | Nome esperado no Datadog | Dimensões | Teto aproximado de séries lógicas | Justificativa |
| --- | --- | --- | ---: | --- |
| `garage_flow_service_orders_total` | `garage_flow.service_orders.count` | nenhuma | 1 | volume de OS |
| `garage_flow_service_order_status_transitions_total` | `garage_flow.service_order_status_transitions.count` | `from_status`, `to_status` | 36 | fluxo entre 6 estados |
| `garage_flow_service_order_status_duration_seconds` | `garage_flow.service_order_status_duration_seconds` | `status` | 6 distribuições | duração por etapa |
| `garage_flow_service_order_external_decisions_total` | `garage_flow.service_order_external_decisions.count` | `decision`, `result` | até 18 | decisões externas classificadas |
| `garage_flow_status_notifications_sent_total` | `garage_flow.status_notifications_sent.count` | nenhuma | 1 | envios confirmados |
| `garage_flow_status_notifications_failed_total` | `garage_flow.status_notifications_failed.count` | `error_type` | 7 | falhas de notificação |
| `garage_flow_integration_errors_total` | `garage_flow.integration_errors.count` | `integration`, `error_type` | até 21 | integrações críticas |

Teto de negócio: aproximadamente 90 séries lógicas de counters/gauges mais 6 distribuições de duração. Valores inválidos/inexistentes não aparecem; o teto usa enums fechados. Qualquer novo label ou valor livre exige revisão deste documento antes da implementação.

## Métricas técnicas aprovadas no scrape

| Prometheus | Uso | Observação de cardinalidade |
| --- | --- | --- |
| `http_server_requests_seconds` | tráfego, erro e latência | labels do Spring (`method`, `status`, `outcome`, `uri`, `exception`); rotas devem permanecer templates, não IDs |
| `jvm_memory_used_bytes` | memória JVM | dimensões controladas de área/tipo/pool conforme Micrometer |
| `jvm_threads_live_threads` | threads | baixa cardinalidade |
| `process_cpu_usage` | CPU do processo | baixa cardinalidade |
| `process_uptime_seconds` | presença de telemetria/uptime | baixa cardinalidade |

## Histogramas habilitados deliberadamente

Para permitir p50/p95 agregáveis, a aplicação publica buckets Prometheus para:

- `http.server.requests`: `50ms,100ms,200ms,500ms,1s,2s,5s`;
- `garage.flow.service.order.status.duration`: `30s,1m,5m,15m,1h,4h,8h,24h,48h`.

O Agent usa `histogram_buckets_as_distributions=true`; os buckets viram distribuições Datadog. Isso evita coletar séries `.bucket` como contadores separados, mas não elimina custo/cardinalidade do scrape local nem torna percentis exatos. Percentis são limitados pelos buckets. `collect_counters_with_distributions` permanece desativado; dashboards usam `count:` sobre a distribuição HTTP, não `http_server_requests_seconds.count`.

## Custos que precisam ser confirmados na conta real

1. Quantidade de custom metrics efetivamente contabilizada pela organização/plano.
2. Tratamento/cobrança de distribuições e métricas Kubernetes no plano vigente.
3. Volume de logs ingeridos/indexados durante a validação.
4. Spans ingeridos/indexados e retenção de traces no trial/plano.
5. Métricas AWS se a integração manual for autorizada.
6. Hosts/containers monitorados durante a janela de validação.

Antes e depois de T029, registrar Plan & Usage sem dados sensíveis. Não assumir custo zero após o trial.

## Gatilhos de revisão ou desativação

Revisar imediatamente se ocorrer qualquer item:

- número inesperado de custom metrics ou tags novas;
- erro de limite `max_returned_metrics`;
- explosão de rotas/labels HTTP;
- ingestão de logs além do necessário à demonstração;
- trial perto do fim ou cobrança não autorizada;
- necessidade de manter coleta contínua após a entrega acadêmica.

A desativação segura está em `docs/operations/datadog-agent-install.md`; não remover recursos DossiVerde.
