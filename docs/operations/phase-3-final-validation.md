# Validação final da fase 3 (2026-12-09)

Conta do projeto `192813646576`, região `us-east-2`. Nenhum valor secreto é registrado aqui.

## Pipelines (T033, T037, T039, T041, T043, T044)

| Repositório | Plan em PR | Apply em `develop` | Produção |
| --- | --- | --- | --- |
| `garage-flow-infra-database` | role somente leitura via OIDC | `apply-homologacao` verde (re-plan sem mudanças) | `workflow_dispatch`, environment `producao` com revisor e restrito a `main` |
| `garage-flow-infra-kubernetes` | idem | `apply-homologacao` verde (add-ons EKS, runner CodeBuild, bump de AMI dos nodes com PDB) | idem |
| `garage-flow-auth-lambda` | idem | `apply-homologacao` verde (três Lambdas atualizadas) | environment `producao` criado e restrito; deployer de produção do auth não habilitado por decisão (ADR-008) |
| `garage-flow` | build, testes, Kover, Trivy | `cd.yml`: imagem no ECR e deploy via CodeBuild na VPC, com rollback automático | `AWS_PROD_DEPLOY_ENABLED` indefinido: deploy de produção não executa |

- Push direto em `develop`/`main` é rejeitado ("protected branch hook declined", testado em `garage-flow-infra-database`).
- Aprendizados registrados em `docs/operations/cicd.md`: `backend.tf` gerado no job, lockfile `linux_amd64`, subject OIDC imutável, `workflow_run` usa o `cd.yml` da branch padrão.
- Escopo de produção: pipelines, trust OIDC (`environment:producao`) e aprovação obrigatória estão prontos e restritos; não há namespace/manifests/segredos de produção provisionados, conforme ADR-008 e RFC-004 (homologação e produção compartilham EKS/RDS por isolamento lógico e produção é acionada manualmente). A prova de bloqueio é a aprovação obrigatória do environment.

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
