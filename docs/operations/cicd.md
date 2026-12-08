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
