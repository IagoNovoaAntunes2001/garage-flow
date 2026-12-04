# Evidências de observabilidade — Garage Flow fase 3

**Data de consolidação**: 2026-12-04
**Ambiente de evidência**: cluster Kubernetes local descartável `kind-garage-flow-obs`, Datadog US1 organização compartilhada, segregação por `Garage Flow —`, `service:garage-flow`, `env:homologacao`, `version:obs-validation-20261203`.

Este arquivo consolida somente evidências não sensíveis. Não contém segredos, tokens, documentos completos, e-mails ou IDs de ordens/clientes. A evidência operacional detalhada está em `docs/operations/observability-validation.md`.

## Implementação validada

- Logs JSON com `correlationId`, unified service tags e campos de correlação Datadog.
- Métricas Prometheus/OpenMetrics com cardinality controlada.
- Admission Controller opt-in e tracer Java injetado no workload.
- Endpoint Prometheus separado na porta de management; não exposto pela porta pública.
- Dashboards versionados em `observability/datadog/`.
- Monitores versionados em `observability/datadog/monitors.json`.
- Runbooks e documentação operacional em `docs/operations/`.

## Evidências funcionais principais

| Item | Evidência não sensível |
| --- | --- |
| Tráfego controlado T029 | 45 requisições `obs-validation-c-001..045`; 42×200, 2×401 controlados, 1×201 |
| Logs Datadog | 51 logs correlacionados; 51/51 JSON; 0 termos sensíveis controlados |
| Spans/traces | 31 spans indexados com `correlation_id`, unified tags corretas e 0 termos sensíveis controlados |
| Métricas customizadas | criação de OS, transições, decisão externa e HTTP count observados por API |
| Kubernetes/HPA | CPU/memória e HPA current/min/max observados com `env/service/version` após `labelsAsTags` |
| Ausência/retorno T040 | 14 pontos antes, 0 pontos durante ausência do Agent, retorno em ~2s após DaemonSet pronto; 5/5 logs de retorno |
| Percentis | `includePercentiles=true` criado nas duas distribuições; erro `missing_aggregation` eliminado; séries p50/p95 ainda pendentes de propagação/validação final |
| Dashboards | `Garage Flow — Operação` ID `4i5-cy6-etf`; `Garage Flow — Ordens de serviço` ID `ixm-ed8-7th` |
| Monitores | nove monitores validados pela API e criados; estados iniciais registrados na evidência operacional |

## Limitações explícitas

- A validação foi em kind local por decisão de custo; não valida EKS/CSI/RDS/API Gateway/Lambda reais.
- A lacuna AWS-Datadog permanece até existir infraestrutura AWS autorizada.
- Percentis ainda precisam de reconfirmação de dados antes de demonstrar widgets p50/p95 como preenchidos.
- Monitores possuem canal de e-mail escolhido pelo responsável configurado diretamente no Datadog; endereço não é versionado e canal DossiVerde não foi usado.
- O monitor de memória entrou em `Alert` no workload local, evidenciando funcionamento da avaliação, mas não houve notificação por ausência de destinatário.
- Usage/billing indicou incremento bruto aproximado de 2,39 MiB de spans ingeridos na hora inicial da validação; interpretar como ordem de grandeza em organização compartilhada.

## Como explicar na demonstração

1. Abrir primeiro `Garage Flow — Operação`, selecionar `env=homologacao`, `service=garage-flow` e `version=obs-validation-20261203`.
2. Explicar tráfego, erros, CPU/memória versus requests/limits e HPA.
3. Abrir `Garage Flow — Ordens de serviço` e explicar funil de OS, decisões externas, notificações e duração por status.
4. Mostrar logs filtrando por um correlation ID controlado e explicar a correlação com traces.
5. Mostrar monitores com prefixo `Garage Flow —` e deixar claro que canal de notificação ainda é pendência de T038.
