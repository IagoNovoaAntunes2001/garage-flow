# RFC-001: Arquitetura de nuvem da fase 3

**Status**: aprovada (decisão confirmada em 2026-12-03, registrada em `specs/004-fase-3-corporativa/plan.md`)
**Data**: 2026-12-08 (redação retroativa do desenho já implementado)
**Relacionamentos**: ADR-001, ADR-002, RFC-003, T059

## 1. Contexto e problema

A fase 3 exige API na nuvem com API Gateway, function serverless de autenticação, aplicação em Kubernetes, banco gerenciado e observabilidade, com IaC em repositórios separados.

## 2. Proposta

API Gateway HTTP na frente de um Lambda authorizer; aplicação Kotlin em EKS atrás de VPC Link/NLB; RDS PostgreSQL privado; Lambdas para autenticação CPF e notificações; ECR, Secrets Manager e Datadog. Diagrama em `../phase-3-components.md`; contratos entre repositórios em `../phase-3-repo-contracts.md`.

## 3. Alternativas consideradas

- Apenas EKS com ingress próprio: exigiria JWT/CORS/rate limit na aplicação e não atende ao requisito de API Gateway/serverless.
- ECS/Fargate: menos aderente ao requisito de Kubernetes.

## 4. Impactos e riscos

Custo recorrente de EKS, NAT, RDS e endpoints VPC; Single-AZ e NAT único aceitos para o contexto acadêmico (T050). Homologação foi provisionada de forma temporária e pode ser desligada (T074).
