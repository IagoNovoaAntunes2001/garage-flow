# Baseline do monorepo — início da fase 3

**Data de registro**: 2026-12-03
**Responsável pelo registro**: sessão de implementação da spec 004 (T003)
**Propósito**: ponto de referência antes da separação em quatro repositórios, da migração de Terraform state e das integrações externas da fase 3. Qualquer divergência futura contra este baseline deve ser explicada em RFC/ADR ou no handoff da fase.

## 1. Repositório e Git

| Item | Valor observado |
| --- | --- |
| Repositório remoto | `https://github.com/IagoNovoaAntunes2001/garage-flow` (público) |
| Workspace local autorizado | `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow` |
| Branch de trabalho | `feature/fase3-observabilidade-datadog` |
| Commit base (HEAD da branch no registro) | `32eb4f12002a8a1deb0e1d7325cb5ffe9baefe0a` — merge PR #33 (`chore/sync-main-into-develop`), 2026-11-01 |
| Branch padrão remota | `main` |
| Branches remotas relevantes | `main`, `develop`, `origin/HEAD -> main` |
| Estado do working tree no registro | artefatos da fase 3 untracked: `docs/development/phase-3-*.md`, `docs/operations/`, `specs/003-observabilidade-datadog/`, `specs/004-fase-3-corporativa/` — **não apagar, não resetar, não usar `git clean`** |
| Colaboradores confirmados na consulta | somente `IagoNovoaAntunes2001`; `soat-architecture` ainda **ausente** (pendência do enunciado) |

## 2. Proteção de branches (consulta API GitHub em 2026-12-03)

| Branch | Checks obrigatórios | Enforce admins | Force push |
| --- | --- | --- | --- |
| `main` | `build`, `branch-policy` | true | bloqueado |
| `develop` | `build`, `branch-policy` | true | bloqueado |

Convenção confirmada em 2026-12-03: `develop` = homologação, `main` = produção.

## 3. Environments GitHub e variáveis de deploy

Environments existentes: `aws`, `aws-database`, `aws-infrastructure`, `aws-plan`.

Variáveis referenciadas pelos workflows (nomes apenas, valores nunca no repositório):

- `AWS_DEPLOY_ENABLED` — gate do deploy da aplicação em `main` (atualmente sem trilha de homologação em `develop`);
- `DATABASE_PROVISION_ENABLED`, `DATABASE_RUNNER_INFRA_ENABLED` — gates do runner de banco;
- `KARPENTER_ENABLED`, `KARPENTER_INFRA_ENABLED` — gates do Karpenter;
- `CODEBUILD_PROJECT_NAME`, `CODEBUILD_DATABASE_PROJECT_NAME`, `CODEBUILD_KARPENTER_PROJECT_NAME`, `CODEBUILD_PLAN_PROJECT_NAME` — runners CodeBuild;
- `AWS_REGION`, `ECR_REPOSITORY_URL`, `RDS_INSTANCE_ID`, `EKS_CLUSTER_NAME`, `KUBECTL_VERSION`;
- `TF_STATE_BUCKET`, `EKS_KUBERNETES_VERSION`, `CLUSTER_ADMIN_ROLE_ARN`, `EKS_PUBLIC_ACCESS_CIDRS`, `JWT_SECRET_ARN`, `CODECONNECTION_ARN`, `DEPLOY_ACTOR_ID`.

**Lacuna registrada**: não existe deploy automático a partir de `develop` (homologação); o deploy AWS ocorre somente em push na `main` condicionado a `AWS_DEPLOY_ENABLED=true`. Esta é a lacuna central da história 2 da spec 004.

## 4. Workflows CI/CD atuais

| Workflow | Função | Gatilhos |
| --- | --- | --- |
| `.github/workflows/ci.yml` | build/test/coverage (`koverVerify` 80%), testes Python do authorizer e do guardrail de banco, build de imagem, scan Trivy CRITICAL, jobs CodeBuild `karpenter`/`database`/`deploy` condicionados a `main` + variáveis | push e pull_request |
| `.github/workflows/branch-policy.yml` | reforça convenção GitFlow de origem/destino de PRs | pull_request para `develop`/`main` |
| `.github/workflows/terraform-plan.yml` | plan Terraform somente leitura via runner CodeBuild `aws-plan` | workflow_dispatch em `main` |

## 5. Inventário Terraform conhecido (state monolítico)

Backend: S3 `garage-flow-tfstate-361659539017-us-east-2`, chave `garage-flow/terraform.tfstate`, região `us-east-2`, `use_lockfile=true`. Bucket criado manualmente (bootstrap fora do Terraform), com versionamento, SSE-S3, bloqueio de acesso público e política HTTPS-only.

Endereços de primeiro nível presentes em `infra/` (52 declarações `resource`, mais os módulos `vpc`, `eks` e `karpenter`, que expandem para dezenas de recursos filhos no state):

- **Rede/plataforma**: módulo `vpc` (2 AZs, NAT único), módulo `eks` (node group `application` t3.small 2–3, add-ons coredns/kube-proxy/vpc-cni/metrics-server/pod-identity), `aws_security_group.*`, `aws_vpc_security_group_*`, regras de ingress/egress NLB↔nodes↔CodeBuild.
- **Banco**: `aws_db_instance.database` (PostgreSQL 16.13, db.t4g.micro, Single-AZ, backup 1 dia, senha mestra gerenciada pelo RDS), `aws_db_subnet_group.database`, `aws_security_group.database`.
- **Borda/gateway**: `aws_apigatewayv2_api/stage/routes/integration/vpc_link/authorizer`, `aws_lb.gateway` (NLB interno), `aws_lb_listener`, `aws_lb_target_group`, `aws_autoscaling_attachment`, `aws_lambda_function.authorizer` + role/policies/`aws_lambda_permission`.
- **ECR/imagens**: `aws_ecr_repository.application`.
- **Segredos/acesso da aplicação**: `aws_iam_role.application_secrets`, `aws_iam_role_policy.application_secrets`, `aws_eks_pod_identity_association.application_secrets` (Secrets Manager `garage-flow/jwt`, `garage-flow/bootstrap-admin`, `garage-flow/integration`, `garage-flow/database-app` — criados/gerenciados conforme `infra/application-secrets.tf`).
- **Runners CI**: 4 projetos CodeBuild (`deploy`, `database`, `karpenter`, `plan`) + webhooks + log groups + roles/policies + security group do deploy runner.
- **Karpenter**: módulo `karpenter` e IAM associado, opcional via `enable_karpenter`.

Outputs exportados hoje: `cluster_name`, `database_endpoint`, `database_master_secret_arn`, `image_repository_url`, `api_gateway_url`, `application_secrets_role_arn`.

Recursos de bootstrap **fora** do state: bucket de tfstate, conexão CodeConnections `garage-flow-github`, segredo JWT bruto referenciado por `jwt_secret_arn`.

## 6. Aplicação e banco

- Kotlin 2.2.21 / JVM 17, Spring Boot 4.0.9, monólito modular (`customer`, `vehicle`, `catalog`, `inventory`, `serviceorder`, `authentication`, `metrics`, `records`, `shared`).
- 15 tabelas via Flyway (`V1` 13 tabelas, `V2` `external_decision_receipts`, `V3` `status_notifications`).
- Cobertura mínima exigida: 80% linhas (`koverVerify`).
- Login atual: administrador por username/password com JWT ADMIN HS256; authorizer da fase 2 valida somente ADMIN; **não existe autenticação de cliente por CPF**.
- Notificações: outbox `status_notifications` + worker SMTP (Mailpit local); e-mail desabilitado no ambiente AWS por decisão da equipe.
- Observabilidade: `CorrelationIdFilter` com lacuna conhecida (MDC removido antes do log `http_request`); Actuator expõe somente `health`; sem Prometheus/tracing.

## 7. Custos registrados (fase 2, `docs/architecture/phase-2-aws-cost-estimate.md`)

Subtotal estimado em 2026-10-30 para `us-east-2`: **≈ US$ 0,2026/h (~US$ 147,90/730h)** somando EKS suporte padrão, 2× EC2 t3.small, RDS db.t4g.micro Single-AZ e 1 NAT Gateway — sem EBS/IPv4/tráfego/backups/logs/ECR/Secrets/CodeBuild/gateway/NLB/Lambda. Conta com restrições de plano gratuito (t3.medium recusado; backup de 7 dias recusado, provisionado com 1 dia). CodeBuild usa `BUILD_GENERAL1_SMALL` dentro da franquia mensal quando possível. Datadog ainda **não** tem custo associado; guardrails em `docs/operations/datadog-account.md`.

## 8. Evidências da fase 2 existentes

- `docs/submission/phase-2-validation.md`, `checklist.md`, `phase-2-video-script.md`, `phase-2-submission-template.md`;
- `docs/security/phase-2-image-scan.md`, `vulnerability-report.md`;
- `docs/architecture/hpa-load-validation.md` (citada em T047), `phase-2-karpenter.md`, `phase-2-oidc-investigation.md`, `phase-2-performance.md`, `phase-2-proposed.md`;
- validação RDS via `k8s/demo/rds-validation.yaml` em 2026-11-01: PostgreSQL 16.13, migração 3, seis OS persistidas, plan subsequente vazio.

## 9. Estado das frentes da fase 3 no registro

| Frente | Estado |
| --- | --- |
| Repositórios `garage-flow-auth-lambda`, `garage-flow-infra-kubernetes`, `garage-flow-infra-database` | **não criados** |
| `soat-architecture` como colaborador | pendente em todos os repos |
| Backup do Terraform state | **não executado ainda** — ver T004 e `infra/README.md` |
| Autenticação CPF serverless | não implementada |
| Notificações serverless | não implementadas (decisão confirmada, T075–T081) |
| Observabilidade Datadog | especificada (spec 003); implementação local em andamento nesta branch |
| Vídeo/PDF final | não iniciados |

## 10. Riscos carregados da fase 2

1. NAT Gateway único e RDS Single-AZ são pontos únicos de falha aceitos por custo (T050 deve formalizar).
2. Trecho gateway→NLB→aplicação usa HTTP interno sem TLS.
3. Endpoint público do EKS restrito por CIDRs que precisam manutenção.
4. `enable_irsa=false` por bloqueio de OIDC na conta; Pod Identity usado como alternativa.
5. State único concentra todos os recursos: qualquer `state mv` incorreto pode propor recriação de RDS/EKS — daí a obrigatoriedade do backup (T004) e da migração controlada (T029–T037).

## 11. Adendo de reconciliação — 2026-12-04

Este adendo não altera a fotografia histórica de 2026-12-03; ele registra fatos novos que mudam a estratégia de execução:

- PR #35 integrou a branch `feature/fase3-observabilidade-datadog` em `develop` em 2026-12-04; a validação de observabilidade continua limitada a kind local até revalidação em EKS real.
- Os três repositórios novos existem com `main`/`develop`, mas estavam sem proteção e com apenas README inicial na leitura de 2026-12-04; `soat-architecture` não foi encontrado como colaborador nos quatro repositórios.
- Não foi encontrado backup aproveitável do Terraform state antigo: o diretório documentado de backups locais está vazio e o bucket original não pôde ser lido a partir do projeto AWS atualmente acessível. Nenhum conteúdo de state foi baixado.
- A estratégia de separação de infraestrutura passa a ser reprovisionamento greenfield, formalizada em `terraform-state-backup-inventory.md`, RFC-003 e ADR-005.
