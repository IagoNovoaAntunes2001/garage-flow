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
| Percentis | `includePercentiles=true` nas duas distribuições; com tráfego novo em 16:00Z e transições fictícias em 16:02–16:03Z, p50/p95 de HTTP e duração de OS apresentaram séries; monitor p95 passou a `OK` |
| Dashboards | `Garage Flow — Operação` ID `4i5-cy6-etf`; `Garage Flow — Ordens de serviço` ID `ixm-ed8-7th` aplicados e reconciliados; filtros de duração por status usam valores minúsculos observados |
| Monitores | nove monitores publicados com canal externo configurado fora do repositório; contadores esparsos corrigidos com `default_zero`; monitores de entrega, integração e lease terminaram `OK` em 18:27Z |
| Falha controlada | T040 validou ausência/retorno do Agent; T039 provocou falha SMTP fictícia no kind, alerta de entrega às 16:13:37Z, e-mail confirmado pelo responsável, três entregas para Mailpit local às 16:15:39Z e monitores recuperados às 18:27Z |

## Limitações explícitas

- A validação foi em kind local por decisão de custo; não valida EKS/CSI/RDS/API Gateway/Lambda reais.
- A lacuna AWS-Datadog permanece até existir infraestrutura AWS autorizada.
- Monitores possuem canal de e-mail escolhido pelo responsável configurado diretamente no Datadog; endereço não é versionado e canal DossiVerde não foi usado.
- Antes da falha T039, o monitor de memória estava em `Alert` no workload local. O evento e `lastNotifiedTs` de 15:39Z são anteriores à configuração do destinatário em 15:46Z; não há confirmação de e-mail entregue desse evento.
- Atualização posterior: a falha T039 revelou que contadores esparsos não recuperavam monitores por ausência de pontos; após correção autorizada com `default_zero`, entrega e integração emitiram `[Recovered]` e terminaram `OK` em 18:27Z.
- Usage/billing indicou incremento bruto aproximado de 2,39 MiB de spans ingeridos na hora inicial da validação; interpretar como ordem de grandeza em organização compartilhada.

## Como explicar na demonstração

1. Abrir primeiro `Garage Flow — Operação`, selecionar `env=homologacao`, `service=garage-flow` e `version=obs-validation-20261203`.
2. Explicar tráfego, erros, CPU/memória versus requests/limits e HPA.
3. Abrir `Garage Flow — Ordens de serviço` e explicar funil de OS, decisões externas e notificações. O widget de duração remoto já foi reconciliado com as tags minúsculas observadas.
4. Mostrar logs filtrando por um correlation ID controlado e explicar a correlação com traces.
5. Mostrar monitores com prefixo `Garage Flow —`: T039 está concluída com detecção, e-mail confirmado pelo responsável e recuperação documentada.
