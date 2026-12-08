# Diagrama de componentes — fase 3 (T059)

Fontes: `phase-3-repo-contracts.md`, `phase-3-network-flow.html`, specs 003/004. Estado: homologação temporária validada;
produção ainda não provisionada.

```mermaid
flowchart LR
    Cliente([Cliente / CUSTOMER])
    Admin([Administrador / ADMIN])

    subgraph AWS["AWS us-east-2 (conta do projeto)"]
        APIGW["API Gateway HTTP\nrate limit no stage"]
        AUTHZ["Lambda authorizer\nJWT ADMIN/CUSTOMER"]
        AUTH["Lambda auth CPF\nPOST /auth/customer/token"]
        SM[("Secrets Manager\nJWT, credenciais")]
        subgraph VPC["VPC"]
            VPCL["VPC Link + NLB"]
            subgraph EKS["EKS garage-flow-shared (Cluster Autoscaler + HPA)"]
                APP["garage-flow (Kotlin/Spring)\nns homologacao / producao"]
                DD["Datadog Agent"]
            end
            RDS[("RDS PostgreSQL\nbancos logicos por ambiente")]
            VPCE["VPC endpoints\nSecrets Manager, SQS"]
        end
        ECR[("ECR")]
        SQS["SQS FIFO + DLQ"]
        NOTIF["Lambda notificacoes"]
        DDB[("DynamoDB\nidempotencia")]
        SES["Amazon SES"]
    end
    DDOG[["Datadog SaaS\nlogs, traces, metricas, dashboards"]]

    Cliente -->|login CPF| APIGW
    Cliente & Admin -->|rotas protegidas| APIGW
    APIGW --> AUTHZ
    APIGW -->|publica| AUTH
    AUTH -->|SELECT readonly| RDS
    AUTH & AUTHZ --> SM
    APIGW --> VPCL --> APP
    APP --> RDS
    APP -->|outbox publica| SQS --> NOTIF --> DDB
    NOTIF --> SES --> Cliente
    ECR -. imagem .-> APP
    APP & DD --> DDOG
```

## Responsabilidade por repositório

| Componente | Repositório | State Terraform |
| --- | --- | --- |
| VPC, EKS, ECR, API Gateway, NLB/VPC Link, Pod Identity, Cluster Autoscaler | `garage-flow-infra-kubernetes` | `shared` (plataforma) |
| RDS, subnet group, secrets de banco | `garage-flow-infra-database` | `shared` (banco) |
| Lambdas auth/authorizer/notificacoes, SQS, DynamoDB, SES | `garage-flow-auth-lambda` | por ambiente |
| Aplicação, Dockerfile, migrations, manifests, Datadog | `garage-flow` | n/a |

Homologação e produção compartilham cluster e RDS físicos (D4), isolados por namespace, banco lógico/credenciais,
secrets e tags. Todo o tráfego público passa pelo API Gateway; o RDS não é público.
