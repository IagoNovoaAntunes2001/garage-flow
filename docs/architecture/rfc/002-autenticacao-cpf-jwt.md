# RFC-002: Autenticação de cliente por CPF com function serverless e JWT

**Status**: aprovada (decisão confirmada em 2026-12-03, registrada em `specs/004-fase-3-corporativa/plan.md`)
**Data**: 2026-12-08 (redação retroativa do desenho já implementado)
**Relacionamentos**: ADR-004, T008, T028, T060

## 1. Contexto e problema

Clientes precisam acessar seus dados sem senha, por CPF, sem expor o CPF nem permitir enumeração; o administrador já usa JWT.

## 2. Proposta

Rota pública `POST /api/v1/auth/customer/token` invoca uma Lambda que valida o CPF, consulta cliente ativo com credencial somente leitura e emite JWT (sub UUID técnico, `roles=[CUSTOMER]`, issuer/audience próprios, expiração curta, sem refresh). O Lambda authorizer valida o token por rota e a aplicação reforça a autorização por dono. Respostas de falha são genéricas (401) e há rate limit no stage. Detalhes: `phase-3-repo-contracts.md` §4 e `docs/security/cpf-auth-threat-model.md`.

## 3. Alternativas consideradas

- Cognito: exigiria cadastro/senha de cliente, fora do requisito de CPF.
- Emissão dentro da aplicação: acopla login público ao workload e não demonstra a function serverless.

## 4. Impactos e riscos

CPF sem segundo fator é um segredo fraco; mitigação por rate limit, resposta genérica e token curto. Validação de rate limit por IP e CORS ainda pendente (T046).
