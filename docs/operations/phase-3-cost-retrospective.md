# Retrospectiva de custos AWS + Datadog — fase 3 (T074)

**Data**: 2026-12-08
**Fontes**: `docs/architecture/phase-2-aws-cost-estimate.md`, `docs/architecture/adr/007-*.md`, `docs/architecture/adr/008-*.md`, `docs/operations/datadog-cost-cardinality-review.md`.

> Os valores abaixo são estimativas de preço público on-demand em `us-east-2`, sem créditos, impostos ou franquias. O consumo real autoritativo está em **AWS Billing / Cost Explorer** e **Datadog Plan & Usage**; copiar esses números para a seção "Valores reais" antes da entrega.

## 1. O que gera custo recorrente

| Recurso | Dono (state) | Custo aproximado | Observação |
| --- | --- | ---: | --- |
| EKS control plane | `garage-flow-infra-kubernetes` | US$ 0,100/h | maior item fixo |
| 2 nodes `t3.small` (até 3 com Cluster Autoscaler) | `garage-flow-infra-kubernetes` | US$ 0,0832/h (+ US$ 0,0416/h por node extra) | ADR-007 |
| RDS PostgreSQL `db.t4g.micro` Single-AZ | `garage-flow-infra-database` | US$ 0,016/h | backup de 1 dia |
| NAT Gateway | `garage-flow-infra-kubernetes` | US$ 0,045/h + tráfego | ponto único de falha, aceito |
| API Gateway, VPC Link, NLB interno | `garage-flow-infra-kubernetes` | variável | NLB cobra por hora |
| Lambdas (authorizer, auth, notificações), SQS, SES | `garage-flow-auth-lambda` | desprezível no volume de demonstração | |
| CodeBuild `BUILD_GENERAL1_SMALL` | repos de infra | dentro da franquia salvo excedente | |
| ECR, Secrets Manager, EBS, CloudWatch Logs | vários | pequeno | |
| Datadog (organização compartilhada) | `garage-flow-infra-kubernetes` (`datadog.tf`) | conforme plano da organização | cardinalidade controlada (ver revisão de custo) |

Subtotal base de compute fixo: **US$ 0,2442/h** (EKS + 2 nodes + RDS + NAT), cerca de US$ 5,86 por 24 h e US$ 178 por 730 h, mais gateway, tráfego e extras.

## 2. O que permanece ativo e o que pode ser desligado

| Item | Situação | Ação sugerida após a avaliação |
| --- | --- | --- |
| EKS + nodes + NAT + NLB/API Gateway | ativo para a demonstração | desligar via `terraform destroy` no repo de infra, com autorização explícita |
| RDS | ativo | tirar snapshot final e destruir; guard anti-destroy exige confirmação deliberada |
| Bucket de state e conexão `garage-flow-github` | bootstrap manual, fora do Terraform | remover por último, após esvaziar versões do bucket |
| Segredos no Secrets Manager criados manualmente (`garage-flow/jwt` etc.) | fora do state | agendar exclusão |
| Datadog | organização compartilhada | desinstalar o Agent e remover monitores/dashboards `Garage Flow —` |

## 3. Reprovisionamento

1. Restaurar/criar bucket de state e credenciais (`docs/operations/phase-3-aws-readonly-checkpoint.md`).
2. `garage-flow-infra-database`: apply, bootstrap de bancos/roles (`docs/database-bootstrap.md`), restore do snapshot se necessário.
3. `garage-flow-infra-kubernetes`: bootstrap de OIDC/roles, plataforma, Cluster Autoscaler e Datadog.
4. `garage-flow-auth-lambda`: authorizer e notificações.
5. Aplicação: deploy pelo pipeline em `develop`, depois `main` com aprovação.

Cada passo exige revisão do `plan` (sem destroy inesperado) e de custo.

## 4. Lições

- NAT, EKS e RDS dominam o custo; o isolamento lógico (ADR-008) evitou duplicá-los.
- O Cluster Autoscaler (ADR-007) deu elasticidade só enquanto há carga, sem pagar um terceiro node fixo.
- Cardinalidade de métricas Datadog foi limitada por lista fechada e enums, evitando custo de métricas customizadas.

## 5. Valores reais (consultados em 2026-12-09)

Conta compartilhada com outro projeto (`dossiverde`); os valores abaixo são da conta inteira, não só do Garage Flow.

| Fonte | Período | Valor |
| --- | --- | --- |
| AWS Cost Explorer, custo bruto (sem créditos) | 2026-12-01 a 2026-12-09 | US$ 34,65 |
| AWS créditos aplicados | mesmo período | US$ -34,65 (custo líquido ≈ US$ 0) |
| Principais serviços (bruto) | mesmo período | EKS 9,91; CloudTrail 5,49; EC2-Other (NAT) 5,25; EC2 compute 3,29; VPC 3,28; WAF 1,86; ELB 1,80; RDS 1,50 |
| Datadog `estimated_usage` (organização inteira) | últimos 7 dias | hosts máx. 4; métricas customizadas máx. 407; logs 3.373 eventos; APM 715 MB ingeridos |

CloudTrail e WAF pertencem ao outro projeto da conta. O Cost Explorer tem defasagem de até 24 h. O runner de deploy adicionado em 2026-12-09 (CodeBuild `BUILD_GENERAL1_SMALL`) cobra por minuto de build, dentro da franquia mensal; o bucket de bundles expira objetos em 7 dias.
