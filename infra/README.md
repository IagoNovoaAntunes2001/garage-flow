# Infraestrutura — notas de transição (fase 3)

O Terraform que vivia neste diretório foi extraído para repositórios próprios, com states novos (greenfield, ADR-005 / RFC-003). Os states novos foram validados com `plan` sem alterações (T032, T036) antes da remoção daqui.

| Antes (`infra/`) | Agora |
| --- | --- |
| RDS, SG, subnet group, secrets do banco, `codebuild-database.tf`, `check_database_plan.py` | `garage-flow-infra-database` (`terraform/`, `scripts/check_plan.py`) |
| VPC, EKS, ECR, API Gateway/VPC Link/NLB, Pod Identity, Cluster Autoscaler, Karpenter, runners CodeBuild | `garage-flow-infra-kubernetes` (`terraform/`, `bootstrap/`, `kubernetes/`) |
| Lambda authorizer (`infra/authorizer`) | `garage-flow-auth-lambda` (`src/garage_flow_auth/authorizer.py`) |

Este repositório mantém apenas o código da aplicação e os manifests Kubernetes da carga (`k8s/`). Nenhum recurso AWS é provisionado a partir daqui.

## Reprovisionamento

Seguir a ordem em `docs/operations/phase-3-rollback.md` e `docs/operations/cicd.md`: banco, plataforma Kubernetes, authorizer e, por último, a aplicação. Não reutilizar states entre repositórios e não executar `apply`/`destroy` sem autorização e revisão de custo.

O conteúdo anterior deste README (runners CodeBuild, backend remoto, integração Datadog, gateway) permanece no histórico do Git antes do commit que o substituiu.

`scripts/backup_terraform_state.sh` é mantido apenas como referência histórica de backup de state.
