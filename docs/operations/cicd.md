# CI/CD da fase 3 (T033, T037, T039, T041)

**Estado:** workflows escritos e desligados por variavel. Nenhuma role, OIDC provider,
environment ou variavel foi criado na AWS/GitHub. T044 (validacao real) segue aberta.

## Modelo

| Evento | Infra (database, kubernetes, auth) | Aplicacao (`garage-flow`) |
| --- | --- | --- |
| Pull request | `ci.yml` (fmt/validate/plan local) e `cd.yml` job `plan` (role somente leitura, `check_plan.py` bloqueia `delete`/replace) | `ci.yml` (build, testes, Kover, Trivy) |
| Push em `develop` | `plan` + `apply-homologacao` (environment `homologacao`) | `cd.yml` apos `Build and test` verde: build, scan, push ECR, deploy em `homologacao` com rollback automatico |
| `main` | `workflow_dispatch` -> `apply-producao` (environment `producao`, aprovacao obrigatoria) | deploy `producao` somente com `AWS_PROD_DEPLOY_ENABLED=true` |

Plataforma e RDS sao compartilhados (state `shared`): o apply automatico ocorre
**so em `develop`**; producao e manual e aprovada, nunca por merge em ambas as branches.
O `concurrency` serializa applies por state.

## Autenticacao (GitHub OIDC)

- `garage-flow-infra-kubernetes/bootstrap/github-oidc` cria o provider OIDC (`enable_github_oidc=false` por padrao).
- `bootstrap/deploy-access` aceita `github_oidc_provider_arn` e `github_oidc_subjects` (mapa por deployer,
  subjects exatos `repo:ORG/REPO:environment:NAME`, sem curingas) e adiciona `AssumeRoleWithWebIdentity`
  as roles deployer existentes. Sem os valores, nada muda.
- Cada repo usa `AWS_PLAN_ROLE_ARN` (leitura + lock do state) e `AWS_DEPLOY_ROLE_ARN` (deployer existente).
  A role de plan somente leitura ainda precisa ser criada no checkpoint IAM.
- O deploy da aplicacao exige access entry/RBAC da role no EKS (namespace-scoped), tambem no checkpoint.

## Variaveis por environment (sem valores)

Comuns: `AWS_CICD_ENABLED`, `AWS_CICD_APPLY_ENABLED`, `AWS_REGION`, `AWS_PLAN_ROLE_ARN`, `AWS_DEPLOY_ROLE_ARN`,
`TF_STATE_BUCKET`, `TF_VARS_CONTENT` (conteudo nao sensivel do `*.auto.tfvars`).
Chave de state: `TF_PLATFORM_STATE_KEY` (kubernetes), `TF_DATABASE_STATE_KEY` (database), `TF_AUTH_STATE_KEY` (auth, distinta por environment).
Aplicacao: `ECR_REPOSITORY_URL`, `EKS_CLUSTER_NAME`, `RDS_INSTANCE_ID`, `K8S_NAMESPACE`, `KUBECTL_VERSION`, `AWS_PROD_DEPLOY_ENABLED`.
Segredos nunca entram em variaveis: continuam em Secrets Manager via CSI.

## Ordem de ativacao (cada passo com plan revisado e checkpoint)

1. Aplicar `bootstrap/github-oidc` e depois `deploy-access` com os subjects.
2. Criar role de plan somente leitura e access entry do EKS.
3. Criar environments `homologacao` e `producao` (revisores obrigatorios) e as variaveis acima.
4. Ligar `AWS_CICD_ENABLED`, validar o plan em PR; so entao `AWS_CICD_APPLY_ENABLED`.
5. T044: mudanca pequena e reversivel por repositorio, com evidencia.

## Limites conhecidos

- `workflow_run` executa o `cd.yml` da branch padrao do repositorio.
- Manifests de producao (namespace/segredos) ainda nao existem; o deploy `producao` esta apenas parametrizado.
- Os jobs `karpenter`/`database`/`deploy` via CodeBuild foram removidos do `ci.yml` (substituidos); `infra/` legado sai em T038.

## Estado de ativação — 2026-12-08

Conta do projeto confirmada: `192813646576` (EKS `garage-flow-shared`, RDS `garage-flow-shared-postgres`, bucket de state `garage-flow-tfstate-65bffaaaac8a-us-east-2`).

- Provider OIDC do GitHub já existia na conta (singleton); foi reutilizado, `bootstrap/github-oidc` não foi aplicado.
- `bootstrap/deploy-access` aplicado com 0 add / 3 change / 0 destroy: trust `AssumeRoleWithWebIdentity` com subjects exatos `environment:homologacao` nas roles `platform`, `database` e `auth-homologacao`. Plan seguinte: sem diferenças. Produção não foi habilitada.
- Environments `homologacao` e `producao` (revisor obrigatório) criados nos quatro repositórios; variáveis não sensíveis de homologação definidas.
- **Pendentes** (por isso `AWS_CICD_ENABLED` continua desligado): role de plan somente leitura (`AWS_PLAN_ROLE_ARN`), `TF_VARS_CONTENT` por repositório, access entry/RBAC da role no EKS para o deploy da aplicação, e T044.

### Atualização — 2026-12-08 (plan via OIDC ativo)

- Os repositórios usam **subject OIDC imutável** (`repo:OWNER@id/REPO@id:environment:NAME`); os trusts foram reaplicados nesse formato (0 add / 4 change / 0 destroy) e a validação de `deploy-access` aceita `@id`.
- Role `garage-flow-plan-readonly` criada (`ReadOnlyAccess` + leitura/lock dos três states), em `garage-flow-infra-kubernetes:bootstrap/deploy-access` (opt-in `enable_plan_role`).
- `AWS_PLAN_ROLE_ARN` e `TF_VARS_CONTENT` (somente IDs/ARNs, sem segredos) definidos no environment `homologacao` dos três repos de infra; `AWS_CICD_ENABLED=true` nesses repos (**só plan**). `AWS_CICD_APPLY_ENABLED` segue **desligado**.
- Lockfiles ganharam hashes `linux_amd64` (o plan usa `-lockfile=readonly`).
- Resultado: job `plan` verde nos PRs dos três repos, sem `delete`/replace segundo `check_plan.py`.
- Plans locais com o mesmo tfvars: database **No changes**; kubernetes 0/3/0 (apenas bump de build de add-ons EKS); auth-lambda 0/3/0 (hash do zip das três Lambdas).
- Ainda pendentes: access entry/RBAC da role de deploy no EKS e variáveis do app (`garage-flow`: `AWS_CICD_ENABLED`), apply automático e T044.

### Atualização — 2026-12-09 (apply de homologação validado)

- **Bug corrigido:** o `backend.tf` é ignorado pelo Git, então o CI planejava contra state local vazio (`N to add`) e o primeiro apply falhou com "already exists" (nada foi criado/alterado). Os três `cd.yml` agora geram `backend.tf` (S3) antes do `init`. Os "plans verdes" anteriores a essa correção não eram confiáveis; os posteriores batem com o plan local.
- **`infra-database`:** `apply-homologacao` verde, sem mudanças. `AWS_CICD_APPLY_ENABLED=true`.
- **`infra-kubernetes`:** `apply-homologacao` verde. O primeiro apply foi parcial (`vpc-cni` ok; `coredns`/`kube-proxy` 403); a role de deploy recebeu `eks:UpdateAddon` restrito a esses add-ons e o re-apply concluiu (coredns `eksbuild.42`, kube-proxy `eksbuild.45`). `AWS_CICD_APPLY_ENABLED=true`.
- **`auth-lambda`:** plan ok, mas `apply-homologacao` falha na leitura de SQS/DynamoDB/SES porque a role `garage-flow-auth-homologacao-deployer` não tem permissões de notificações. `AWS_CICD_APPLY_ENABLED` foi removido até estender a policy.
- **Aplicação (`garage-flow`):** o `cd.yml` usa `workflow_run`, que só executa a versão presente na branch padrão (`main`). Enquanto `develop` não for promovida a `main`, o deploy automático não dispara. `AWS_CICD_ENABLED` ainda não foi ligado nesse repo.

### Atualização — 2026-12-09 (deploy da aplicação)

- `develop` promovida a `main` (PR #64); `cd.yml` agora existe na branch padrão e o `workflow_run` dispara em `develop`. Produção segue `skipped` (`AWS_PROD_DEPLOY_ENABLED` indefinido).
- Corrigidos até o `kubectl`: `ecr:BatchGetImage` e `rds:DescribeDBInstances` na role `garage-flow-platform-deployer`; o workflow passou a renderizar host RDS, fila SQS, tag de versão e `NOTIFICATIONS_ENABLED` reais (antes aplicava placeholders e regravava `DATABASE_URL` sem `sslmode` e com banco errado). `kubectl diff` contra homologação: apenas a tag de versão muda.
- `auth-lambda`: policy de notificações e `UpdateFunctionCode`/`UpdateFunctionConfiguration` adicionadas ao deployer (`enable_auth_homologacao_notifications`); `apply-homologacao` verde e as três Lambdas `Active/Successful`. `AWS_CICD_APPLY_ENABLED=true` nos três repos de infra.
- **Bloqueio atual:** o endpoint público do EKS aceita só `eks_public_access_cidrs` (IP do operador), então o `kubectl` dos runners hospedados do GitHub dá timeout. Opções: (a) runner dentro da VPC (CodeBuild/self-hosted), (b) abrir o endpoint para os ranges do GitHub Actions (superfície maior), (c) deploy da aplicação por operador. Decisão pendente.

### Atualização — 2026-12-09 (produção)

- Deploy automático de produção validado: `main` → aprovação do environment `producao` → CodeBuild na VPC → namespace `producao`. Detalhes e limitações em `docs/operations/phase-3-final-validation.md`.
- `AWS_PROD_DEPLOY_ENABLED=true` no repositório `garage-flow`; sem a aprovação do revisor nada é implantado.
- `cd.yml` e `deploy-k8s.sh` renderizam por ambiente (`homologacao` → `$NAMESPACE`); produção usa 1 réplica e Service `ClusterIP`.
