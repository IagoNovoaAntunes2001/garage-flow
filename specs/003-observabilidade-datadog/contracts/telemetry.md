# Contrato de telemetria: Observabilidade Datadog

**Data**: 2026-12-03
**Fonte**: [spec.md](../spec.md), [data-model.md](../data-model.md), [research.md](../research.md)

## Contrato de logs

Todo log de requisição HTTP deve ser JSON estruturado e conter, quando aplicável:

```json
{
  "@timestamp": "2026-12-03T00:00:00.000Z",
  "level": "INFO",
  "logger_name": "com.example.techchallenge.shared.infrastructure.observability.CorrelationIdFilter",
  "message": "http_request method=GET path=/api/v1/admin/service-orders status=200 durationMs=42",
  "correlationId": "example-correlation-id",
  "dd.trace_id": "trace-id-injetado-quando-disponivel",
  "dd.span_id": "span-id-injetado-quando-disponivel",
  "service": "garage-flow",
  "env": "homologacao",
  "version": "commit-ou-imagem"
}
```

Regras:

- `correlationId` é obrigatório em logs HTTP e deve ser igual ao cabeçalho `X-Correlation-ID` retornado.
- Caminho deve ser sanitizado; query string e documentos completos não são registrados.
- Exceções devem manter diagnóstico sem dados sensíveis.
- Logs fora de requisição HTTP devem usar campos equivalentes quando houver contexto de OS/notificação.

## Contrato de traces

Atributos mínimos esperados nos traces da aplicação:

| Atributo | Regra |
| --- | --- |
| `service` | `garage-flow` |
| `env` | ambiente controlado |
| `version` | versão implantada |
| `http.method` | método HTTP quando aplicável |
| `http.route` ou recurso equivalente | rota sanitizada, sem documento completo |
| `http.status_code` | status HTTP quando aplicável |
| `correlation_id` ou atributo customizado equivalente | mesmo identificador da requisição quando disponível; preferir configuração restrita de header tag para `x-correlation-id`, sem capturar headers sensíveis |

Traces não devem incluir payload, token, senha, segredo ou documento completo.

## Contrato de métricas customizadas

As métricas abaixo são o contrato funcional inicial. A implementação pode ajustar nomes internos Micrometer, desde que o nome exposto no endpoint Prometheus e a consulta Datadog sejam documentados.

| Métrica | Tipo | Labels permitidas | Quando incrementar/observar |
| --- | --- | --- | --- |
| `garage_flow_service_orders_total` | counter | nenhuma | após persistir criação válida da OS |
| `garage_flow_service_order_status_transitions_total` | counter | `from_status`, `to_status` | após persistir nova entrada de histórico |
| `garage_flow_service_order_status_duration_seconds` | timer/histogram | `status` | ao sair de um status, usando timestamps persistidos |
| `garage_flow_service_order_external_decisions_total` | counter | `decision`, `result` | após processar/rejeitar decisão externa com resultado classificado |
| `garage_flow_status_notifications_sent_total` | counter | nenhuma | após envio confirmado pelo adaptador |
| `garage_flow_status_notifications_failed_total` | counter | `error_type` | após falha classificada ou esgotamento de tentativas |
| `garage_flow_integration_errors_total` | counter | `integration`, `error_type` | após falha operacional relevante de integração |

Nota de nomenclatura: o desenho inicial citava `garage_flow_service_orders_created_total`, mas
`_created` é sufixo reservado pelo modelo Prometheus/OpenMetrics e o client Java sanitiza esse
sufixo do nome base. O nome efetivo versionado é `garage_flow_service_orders_total`; não reintroduzir
`_created` como sufixo do nome base da métrica.

## Endpoint operacional

- O endpoint Prometheus deve ser disponibilizado apenas em canal interno de management.
- O desenho alvo usa porta de management separada da porta pública da aplicação.
- O endpoint não deve ser publicado pelo API Gateway nem expor detalhes além de health e métricas necessárias.
- Se a separação completa não for possível em algum ambiente, a decisão e compensação de segurança precisam ser registradas antes da validação.

## Tags Datadog

Tags unificadas mínimas em workloads e telemetria:

```yaml
tags.datadoghq.com/env: "homologacao-ou-producao"
tags.datadoghq.com/service: "garage-flow"
tags.datadoghq.com/version: "versao-sem-latest"
```

Anotações de instrumentação/scraping devem ficar versionadas no manifesto do workload ou em configuração Helm revisada. `latest` não é aceito para biblioteca de tracing.
