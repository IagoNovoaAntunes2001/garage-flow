# ADR-006: Datadog como plataforma de observabilidade com guardrails de custo

**Status**: aceito
**Data**: 2026-12-08
**Contexto relacionado**: RFC-005, `docs/operations/datadog-cost-cardinality-review.md`, `observability-validation.md`

## Contexto

O projeto exige logs, traces, métricas e dashboards; a organização Datadog é compartilhada e cobrada por uso.

## Decisão

Usar Datadog com Agent no EKS, coleta restrita (logs anotados, lista fechada de métricas, sem labels de alta cardinalidade) e tags padronizadas. Chaves ficam fora do repositório.

## Consequências

- (+) observabilidade unificada validada no EKS real.
- (-) custo recorrente fora da AWS; revisão final pendente (T058).
- (-) novas métricas/labels exigem revisão de cardinalidade.
