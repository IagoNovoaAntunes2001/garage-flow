# Validação final da fase 3 (2026-12-09)

Conta do projeto `192813646576`, região `us-east-2`. Nenhum valor secreto é registrado aqui.

## Pipelines (T033, T037, T039, T041, T043, T044)

| Repositório | Plan em PR | Apply em `develop` | Produção |
| --- | --- | --- | --- |
| `garage-flow-infra-database` | role somente leitura via OIDC | `apply-homologacao` verde (re-plan sem mudanças) | `workflow_dispatch`, environment `producao` com revisor e restrito a `main` |
| `garage-flow-infra-kubernetes` | idem | `apply-homologacao` verde (add-ons EKS, runner CodeBuild, bump de AMI dos nodes com PDB) | idem |
| `garage-flow-auth-lambda` | idem | `apply-homologacao` verde (três Lambdas atualizadas) | environment `producao` criado e restrito; deployer de produção do auth não habilitado por decisão (ADR-008) |
| `garage-flow` | build, testes, Kover, Trivy | `cd.yml`: imagem no ECR e deploy via CodeBuild na VPC, com rollback automático | push em `main` → `cd.yml` → aprovação do environment `producao` → deploy no namespace `producao` (validado em 2026-12-09) |

- Push direto em `develop`/`main` é rejeitado ("protected branch hook declined", testado em `garage-flow-infra-database`).
- Aprendizados registrados em `docs/operations/cicd.md`: `backend.tf` gerado no job, lockfile `linux_amd64`, subject OIDC imutável, `workflow_run` usa o `cd.yml` da branch padrão.


## Aplicação em Kubernetes (T052)

- Deploy por pipeline (`Deploy application`): CodeBuild dentro da VPC renderiza `k8s/` com host RDS, fila SQS, tag e `NOTIFICATIONS_ENABLED` reais e aplica no namespace `homologacao`; `kubectl diff` prévio mostrou só mudança de tag.
- Resultado: Deployment 2/2 Ready, PDB `minAvailable=1`, HPA 2–3, `DATABASE_URL` com `sslmode=verify-full` preservado, fila SQS de notificações preservada.
- Banco e secrets: pods Ready dependem de readiness com banco e dos segredos montados via Secrets Store CSI (Pod Identity).
- Gateway: `https://r59jwsdf38.execute-api.us-east-2.amazonaws.com`.

## Gateway e proteção de rotas (T046)

| Teste | Resultado |
| --- | --- |
| `GET /api/v1/admin/customers` sem token | 401 (authorizer) |
| `GET /api/v1/customer/service-orders` sem token | 401 (authorizer) |
| 24 `POST /api/v1/auth/customer/token` em paralelo | 19 × 429 (throttle 1 req/s, burst 2) |
| `/actuator/prometheus`, `/actuator/health` | 404 (management na porta interna 8081) |
| Login com CPF inválido | 401 genérico (sem enumeração) |
| CORS (`OPTIONS` com `Origin` externo) | 401, sem cabeçalhos CORS: a API é consumida por clientes não-browser; nenhum domínio web é autorizado por decisão |

## Banco e rollback (T042, T049)

- Restore real ensaiado (snapshot → instância temporária → removida): ver `garage-flow-infra-database:docs/backup-restore.md`.
- State remoto versionado (bucket com versionamento e SSE-S3); ordem de reprovisionamento em `phase-3-rollback.md`.

## Custos e observabilidade (T057, T058, T074)

- Custos reais e uso Datadog estimado: `docs/operations/phase-3-cost-retrospective.md`, seção 5.
- Evidências de logs, traces, métricas e dashboards: `docs/operations/observability-validation.md` (a demonstração ao vivo é gravada no vídeo, T070).

## Limpeza de configuração legada

- Removidas as variáveis de repositório de `garage-flow` herdadas da conta antiga (`361659539017`) e do desenho com CodeBuild/Karpenter no monorepo (nomes: `AWS_DEPLOY_ENABLED`, `CLUSTER_ADMIN_ROLE_ARN`, `CODEBUILD_*`, `CODECONNECTION_ARN`, `DATABASE_*`, `DEPLOY_ACTOR_ID`, `ECR_REPOSITORY_URL`, `EKS_*`, `JWT_SECRET_ARN`, `KARPENTER_*`, `KUBECTL_VERSION`, `RDS_INSTANCE_ID`, `TF_STATE_BUCKET`). Permanecem `AWS_CICD_ENABLED` e `AWS_REGION`; os valores reais vivem nos environments.
- Removido `.github/workflows/terraform-plan.yml`, que operava sobre o `infra/` extraído.

## Produção (validada em 2026-12-09)

Isolamento lógico no mesmo EKS/RDS (ADR-008, RFC-004):

- Namespace `producao` (Pod Security `restricted`, NetworkPolicies, ServiceAccount e SecretProviderClass criados no bootstrap; o pipeline não gerencia esses objetos, igual a homologação).
- Banco lógico `garageflow_producao` com roles próprias; segredos `garage-flow/producao/{database-app,database-readonly,jwt,jwt-customer,integration}` (os três últimos criados com valores aleatórios, nunca impressos).
- Role Pod Identity `garage-flow-producao-application`, restrita aos quatro segredos de runtime de produção (Terraform no `garage-flow-infra-kubernetes`).
- Runner CodeBuild com `AmazonEKSEditPolicy` nos namespaces `homologacao` e `producao`.
- Fluxo: push em `main` → `Build and test` → `Deploy application` pausa no environment `producao` (revisor obrigatório, restrito a `main`) → aprovação → imagem no ECR → CodeBuild aplica `k8s/`. As aprovações das execuções de validação foram dadas pelo responsável do repositório.
- Resultado: Deployment `1/1`, readiness `UP`, Flyway V1–V4 no banco de produção, `DATABASE_URL` com `sslmode=verify-full` e `garageflow_producao`.
- **Diferenças deliberadas em relação à homologação:** 1 réplica, Service `ClusterIP`, sem HPA/PDB (cada node comporta um pod de 512 MiB; com HPA 2–3 em homologação e `max=3` nodes não há capacidade para réplicas extras de produção); `NOTIFICATIONS_ENABLED=false`; sem rota no API Gateway nem authorizer/Lambda de produção, portanto produção não tem exposição pública (acesso interno ao cluster). Expor produção exigiria NLB/stage/Lambdas próprios e custo adicional.
- Incidentes resolvidos na validação: (1) a V4 do Flyway falhou porque as tabelas pertencem à role `garageflow_producao_migrate` (senha desativada, como em homologação); a V4 foi aplicada como essa role dentro de uma transação, com o registro correspondente em `flyway_schema_history`, via pod temporário já removido; (2) reexecutar o deploy colidia com a tag imutável do ECR, corrigido usando `github.run_attempt` na tag.
