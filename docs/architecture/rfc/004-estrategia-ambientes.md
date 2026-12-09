# RFC-004: Estratégia de ambientes: develop = homologação, main = produção

**Status**: aprovada (decisão confirmada em 2026-12-03, registrada em `specs/004-fase-3-corporativa/plan.md`)
**Data**: 2026-12-08 (redação retroativa do desenho já implementado)
**Relacionamentos**: ADR-005, RFC-003, T041, T048

## 1. Contexto e problema

É preciso separar homologação e produção sem dobrar o custo de EKS e RDS.

## 2. Proposta

`develop` implanta em homologação e `main` em produção, preservando o GitFlow. Cluster EKS e RDS são físicos e compartilhados, com isolamento lógico por namespace, bancos/credenciais, secrets e tags. Recursos compartilhados têm um único state dono e só são aplicados automaticamente a partir de `develop`; produção é manual com aprovação (`docs/operations/cicd.md`).

## 3. Alternativas consideradas

- Contas/clusters separados: melhor isolamento, custo inviável para o projeto.
- Ambiente único: não atende ao fluxo develop/main.

## 4. Impactos e riscos

Isolamento reduzido (blast radius compartilhado), aceito explicitamente em D4. Revisar antes de qualquer uso real em produção (T048).
