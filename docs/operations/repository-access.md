# Acesso e governança dos quatro repositórios

**Data**: 2026-12-04
**Escopo**: evidência operacional de proteções de branches, skeletons de CI/CD e convite de `soat-architecture`. Este documento não contém segredos nem valores de variables/secrets.

## 1. Proteção de branches

Consulta/verificação via API GitHub em 2026-12-04. Todas as branches abaixo exigem PR antes de merge, checks `build` e `branch-policy`, atualização da branch antes do merge (`strict=true`), `enforce_admins=true`, zero aprovações obrigatórias, force push bloqueado e deletion bloqueada.

| Repositório | `main` | `develop` | Observação |
| --- | --- | --- | --- |
| `garage-flow` | protegida | protegida | configuração preexistente, verificada novamente |
| `garage-flow-auth-lambda` | protegida | protegida | configurada nesta sessão |
| `garage-flow-infra-kubernetes` | protegida | protegida | configurada nesta sessão |
| `garage-flow-infra-database` | protegida | protegida | configurada nesta sessão |

A configuração aplicada nos três repositórios novos reproduz o padrão do repositório principal: `required_approving_review_count=0`, `dismiss_stale_reviews=true`, `require_code_owner_reviews=false`, `require_last_push_approval=false`, `required_linear_history=false` e sem restrições adicionais de atores.

## 2. Skeletons de CI/CD integrados

| Repositório | PR | Merge commit | Checks observados |
| --- | --- | --- | --- |
| `garage-flow-infra-database` | #1 | `f9410cadc42c1e45276835f34f610c49d98122af` | `build` e `branch-policy` passaram |
| `garage-flow-infra-kubernetes` | #1 | `1057d786594b7d45457bb06e2c1ae373a75eb2a5` | `build` e `branch-policy` passaram |
| `garage-flow-auth-lambda` | #1 | `0a233806478f76bcb5f15c21df79f783c7cb609f` | `build` e `branch-policy` passaram |

Os skeletons executam validação local/estática e plan Terraform sem backend remoto, sem credenciais cloud e sem apply. Nenhum recurso AWS foi criado.

## 3. Convite de `soat-architecture`

Em 2026-12-04, convites foram enviados para `soat-architecture` nos quatro repositórios com a permissão solicitada `push`; a API GitHub representa essa permissão como `write` no convite pendente.

| Repositório | Estado em 2026-12-04 |
| --- | --- |
| `garage-flow` | convite pendente de aceite, permissão `write` |
| `garage-flow-auth-lambda` | convite pendente de aceite, permissão `write` |
| `garage-flow-infra-kubernetes` | convite pendente de aceite, permissão `write` |
| `garage-flow-infra-database` | convite pendente de aceite, permissão `write` |

**Importante**: convite pendente não é confirmação de colaborador. T011 e a evidência final de T072 só devem ser marcadas como concluídas quando a conta aceitar o convite e a API confirmar presença como colaboradora.

## 4. Pendências de validação

- Não foi feito teste destrutivo/controlado de push direto. A evidência atual é a configuração efetiva retornada pela API e os checks observados nos PRs. T043 permanece aberta até validação end-to-end explicitamente autorizada e segura.
- Environments GitHub, variables e secrets ainda não foram configurados; eles exigem checkpoint separado e documentação somente de nomes.
- A convenção final de owner/cost-center da T013 ainda não foi fechada.

## Reconfirmação 2026-12-08

`gh api repos/IagoNovoaAntunes2001/<repo>/collaborators/soat-architecture/permission` retornou `write` em garage-flow, garage-flow-auth-lambda, garage-flow-infra-database e garage-flow-infra-kubernetes. Os quatro repositórios aparecem como públicos (`private=false`) na API.

## Reconfirmação 2026-12-09

`soat-architecture` tem permissão `write` (superior à leitura exigida) nos quatro repositórios, que permanecem públicos por decisão do grupo; leitura anônima de `main/README.md` retornou HTTP 200 nos quatro.
