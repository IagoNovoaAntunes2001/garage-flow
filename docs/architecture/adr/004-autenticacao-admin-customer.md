# ADR-004: Autenticação administrativa por JWT HS256 e de cliente por CPF via function serverless

**Status**: aceito
**Data**: 2026-12-08
**Contexto relacionado**: RFC-002, `docs/security/cpf-auth-threat-model.md`

## Contexto

Administradores e clientes têm necessidades distintas: credenciais gerenciadas versus acesso por CPF sem senha.

## Decisão

ADMIN usa JWT HS256 emitido pela aplicação. CUSTOMER obtém JWT em uma Lambda pública que valida CPF e cliente ativo, com issuer/audience e segredo distintos do ADMIN, `sub` técnico (sem CPF) e expiração curta. O Lambda authorizer valida por rota e a aplicação autoriza por dono. Respostas de falha são genéricas.

## Consequências

- (+) separação de segredos e papéis; token sem dado pessoal; anti-enumeração.
- (-) HS256 exige segredo compartilhado entre emissor e validadores (rotação coordenada).
- (-) CPF como único fator é fraco; mitigado por rate limit e token curto, com validação pendente (T046).
