# RFC-005: Observabilidade com Datadog e guardrails de custo

**Status**: aprovada (decisão confirmada em 2026-12-03, registrada em `specs/004-fase-3-corporativa/plan.md`)
**Data**: 2026-12-08 (redação retroativa do desenho já implementado)
**Relacionamentos**: ADR-006, specs/003, T057, T058

## 1. Contexto e problema

A fase 3 exige logs, traces, métricas e dashboards; a organização Datadog é compartilhada e cobrada por volume.

## 2. Proposta

Datadog Agent no EKS com coleta restrita: logs só de containers anotados, lista fechada de métricas OpenMetrics, sem labels de alta cardinalidade (OS, documento, e-mail, placa), tags `project/env/service`. Revisão em `docs/operations/datadog-cost-cardinality-review.md`; validação real em `observability-validation.md`.

## 3. Alternativas consideradas

- CloudWatch/X-Ray: nativo, mas não atende ao requisito de Datadog.
- Coleta total: simples, porém custo e cardinalidade sem controle.

## 4. Impactos e riscos

Custos recorrentes dependem do plano Datadog (T058 pendente). Chaves ficam fora do versionamento.
