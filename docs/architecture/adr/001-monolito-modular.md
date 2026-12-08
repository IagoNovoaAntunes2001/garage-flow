# ADR-001: Monólito modular como arquitetura da aplicação

**Status**: aceito
**Data**: 2026-12-08 (registro retroativo da decisão da fase 1)
**Contexto relacionado**: RFC-001, `modular-monolith.md`, constituição do projeto

## Contexto

O domínio (clientes, veículos, catálogo, estoque, ordens de serviço, orçamento) é fortemente transacional e a equipe é pequena.

## Decisão

Manter uma única aplicação Kotlin/Spring Boot, organizada em módulos por contexto (DDD) com fronteiras explícitas, um único banco e deploy único. Detalhes em `../modular-monolith.md`.

## Consequências

- (+) transações ACID simples, menor custo operacional e de infraestrutura.
- (+) módulos permitem extração futura.
- (-) escala e deploy são conjuntos; mitigado por HPA/Cluster Autoscaler (ADR-007).
- Funções serverless existem apenas onde há fronteira natural (autenticação CPF e notificações).
