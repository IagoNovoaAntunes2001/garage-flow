# Contrato local de ambientes e variaveis — fase 3

**Estado:** contrato parcialmente implementado. Os recursos AWS de
homologacao temporaria ja existem, mas GitHub environments/secrets, protecao
de branches e automacao de deploy ainda nao foram configurados. T041 segue
aberta. `develop` destina-se a homologacao; `main` destina-se a producao.
Plataforma e RDS sao **fisicamente compartilhados**: os dois estados `shared`
nao devem rodar uma vez por branch.

| Repo | Ambiente GitHub futuro | Variaveis/segredos (nomes, sem valores) | Responsavel |
| --- | --- | --- | --- |
| infra-kubernetes | `homologacao`, `producao` (aprovao separada); state unico `shared` | `AWS_REGION`, `TF_VAR_approved_project_account_id`, `TF_STATE_BUCKET`, `TF_PLATFORM_STATE_KEY`, `EKS_KUBERNETES_VERSION`, `CLUSTER_ADMIN_ROLE_ARN`, `EKS_PUBLIC_ACCESS_CIDRS`, `TF_AUTH_STATE_KEY` | plataforma |
| infra-database | `homologacao`, `producao` (mesmo state `shared`) | `AWS_REGION`, `TF_VAR_approved_project_account_id`, `TF_STATE_BUCKET`, `TF_DATABASE_STATE_KEY`, `POSTGRES_VERSION`, `FINAL_SNAPSHOT_IDENTIFIER` | plataforma e DBA |
| auth-lambda | `homologacao`, `producao` (states distintos) | `AWS_REGION`, `TF_VAR_approved_project_account_id`, `TF_STATE_BUCKET`, `TF_AUTH_STATE_KEY`, `ADMIN_JWT_SECRET_ARN`, `CUSTOMER_JWT_SECRET_ARN`, `READONLY_CREDENTIALS_SECRET_ARN`, `DATABASE_CA_BUNDLE_PATH` | functions e DBA |
| garage-flow | `homologacao`, `producao` (workloads distintos) | `AWS_REGION`, `EKS_CLUSTER_NAME`, `ECR_REPOSITORY_URL`, `DATABASE_URL`, `JWT_CUSTOMER_ISSUER`, `JWT_CUSTOMER_AUDIENCE`; segredo `JWT_CUSTOMER_SECRET` **somente via CSI/Secrets Manager** | aplicacao e plataforma |

Nomes adicionais da app (`DATABASE_USERNAME`, `DATABASE_PASSWORD`, `JWT_SECRET`,
`ADMIN_USERNAME`, `ADMIN_PASSWORD`, `QUOTATION_INTEGRATION_SECRET`) existem nos
manifests legados e devem ser mapeados para secret containers **por ambiente**
antes de novos deploys. Nunca colocar valores em tfvars, workflows, state,
PRs ou manifests. Em homologacao, Pod Identity/CSI e o namespace separado ja
foram implementados para o workload da aplicacao; hardcodes operacionais devem
permanecer fora do versionamento ou ser substituidos no momento do deploy.
Roles de deploy e policies de state existem, mas precisam de hardening final
antes de automacao/CI-CD.

Backend proposto, sujeito a checkpoint antes do primeiro plan autenticado:
`garage-flow-infra-kubernetes/bootstrap-deploy-role/terraform.tfstate`,
`garage-flow-infra-kubernetes/bootstrap-state-backend/terraform.tfstate`,
`garage-flow-infra-kubernetes/shared/terraform.tfstate`,
`garage-flow-infra-database/shared/terraform.tfstate`,
`garage-flow-auth-lambda/homologacao/terraform.tfstate` e
`garage-flow-auth-lambda/producao/terraform.tfstate`. O bucket, Region,
locking, versionamento, cifragem e as chaves de homologacao/plataforma/banco
foram confirmados na trilha executada; ownership/operacao final de CI-CD ainda
nao esta implementada. Ler `terraform_remote_state` da function concede acesso
ao **objeto inteiro** do state; evitar valores de segredos em todos os states.

Nenhum workflow pode fazer apply em `shared` por merge em **ambas** as branches.
Antes de automatizar deploy, definir uma unica esteira/approval de recursos
fisicos e uma ordem segura entre branches, e validar isolamento logico
dos workloads/roles/segredos no cluster e banco.
