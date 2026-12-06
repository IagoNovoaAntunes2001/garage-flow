# Contratos-alvo entre os quatro repositórios — fase 3

**Data**: 2026-12-03
**Status**: contrato implementado e parcialmente validado na homologação temporária de 2026-12-06. Plataforma, banco, function, authorizer, rotas e workload foram provisionados; notificações serverless, CD automático, produção e hardening final de CI/IAM continuam pendentes.
**Fontes**: `specs/004-fase-3-corporativa/repo-inventory.md`, `plan.md` (D1–D7 confirmadas), decisões do responsável em 2026-12-03
**Regra fundamental**: cada recurso/conteúdo existe em **exatamente um** repositório e em **exatamente um** Terraform state. É proibida duplicação de código, infraestrutura ou recursos entre repositórios/states.

## 1. Mapa de responsabilidades

| Repositório | Dono de | Não é dono de |
| --- | --- | --- |
| `garage-flow-infra-kubernetes` | VPC, EKS, nodes/Karpenter, ECR, API Gateway, NLB/VPC Link, recurso authorizer/rotas no gateway, runners/plataforma, outputs de plataforma | RDS e secrets de banco; deploy/codigo das functions; imagem da aplicação |
| `garage-flow-infra-database` | RDS PostgreSQL, subnet/security groups de banco, secrets/backup de banco, credenciais de aplicação/leitura, guardrails de plano de banco | VPC/EKS (consome via remote state/outputs); migrations (ficam na aplicação) |
| `garage-flow-auth-lambda` | function de autenticação CPF/emissão JWT, evolução do authorizer (código-fonte e testes), function de notificações serverless, empacotamento e Terraform das functions/fila/barramento/e-mail | infra de rede/cluster/banco compartilhada |
| `garage-flow` | aplicação Kotlin, Dockerfile, migrations Flyway, manifests de workload Kubernetes (Deployment/Service/HPA), OpenAPI, instrumentação/observabilidade, documentação central | VPC/EKS/RDS/gateway Terraform |

**Fronteira implementada em homologação:** código, zip, role e Lambda do authorizer ficam no repo de functions; o state de plataforma cria somente `aws_apigatewayv2_authorizer`, rotas e permissão de invoke referenciando o ARN da function. O authorizer ADMIN legado do monorepo permanece como referência de fase 2 até T038, mas não é controlado pelo novo state.

## 2. Contratos de outputs Terraform

### 2.1 `garage-flow-infra-kubernetes` exporta

| Output | Tipo | Consumidores |
| --- | --- | --- |
| `vpc_id` | string | infra-database, auth-lambda |
| `private_subnet_ids` | list(string) | infra-database, auth-lambda |
| `cluster_name` | string | garage-flow (deploy); `cluster_endpoint` ainda nao exportado |
| `node_security_group_id` | string | infra-database (regras de acesso ao RDS a partir dos nodes) |
| `ecr_repository_url` | string | garage-flow (CI de imagem) |
| `secrets_manager_endpoint_security_group_id` / `secrets_manager_endpoint_id` | string | auth-lambda (ingress 443 neste SG pertence ao state da function) |
| `api_gateway_id` / `api_gateway_execution_arn` / `api_gateway_url` | string | gateway no proprio state, garage-flow (docs/testes) |
| `homologacao_application_role_arn` / `homologacao_pod_identity_association_id` | string | garage-flow (workload/Pod Identity de homologação); roles automáticas de deploy para CI/CD ainda pendentes em T037/T041 |

### 2.2 `garage-flow-infra-database` exporta

| Output | Tipo | Consumidores |
| --- | --- | --- |
| `database_endpoint` / `database_port` / `logical_database_names` | string, number, map | garage-flow, auth-lambda; bancos/roles de homologação já inicializados fora do state |
| `database_security_group_id` | string | auth-lambda (regra Lambda→RDS); banco permite nodes EKS |
| `database_master_secret_arn` | string (ARN) | operações/administração controlada |
| `application_secret_arns` | map(env → ARN) | garage-flow (via Secrets Manager/CSI), nao auth-lambda |
| `customer_readonly_secret_arns` | map(env → ARN) | auth-lambda (consulta de cliente read-only) |

### 2.3 `garage-flow-auth-lambda` exporta

| Output | Tipo | Consumidores |
| --- | --- | --- |
| `auth_lambda_arn` / `auth_lambda_invoke_arn` | string | infra-kubernetes (rota do gateway, outputs locais condicionais) |
| `authorizer_lambda_arn` / `authorizer_lambda_invoke_arn` | string | infra-kubernetes (authorizer do gateway) |
| `notification_function_arn` | string | plataforma/observabilidade |
| `jwt_issuer` / `jwt_audience` | string | garage-flow (validação defesa em profundidade), authorizer |
| `notification_queue_url` / `event_bus_name` | string | garage-flow (publicação de eventos de status) |

### 2.4 Mecanismo de consumo entre states

- Preferência: **`terraform_remote_state` read-only** no backend S3, com chaves distintas por repositório e, quando houver recursos específicos de ambiente, por ambiente/partição lógica. Recursos físicos compartilhados entre homologação/produção precisam ter **um único state dono** e ser consumidos pelos demais como referência read-only; a convenção final de chaves será fechada antes do primeiro apply, conforme RFC-003. Também é admitido `data` source por nome/tag quando o recurso for estável.
- Bootstrap em duas passagens: plataforma (`enable_platform`) cria rede/EKS/API/NLB/endpoint privado sem rota publica; banco (`enable_database`) cria RDS e containers vazios; operador realiza bootstrap SQL/segredos, depois function (`enable_customer_auth`) cria login e authorizer com IDs/ARNs fornecidos. **Somente entao** plataforma ativa `enable_gateway_routes` e `enable_customer_login_route`, lendo os ARNs do state da function. A function e o banco recebem inputs verificados e nao leem state da plataforma na configuracao atual. Nenhum state depende do outro em ambas as direcoes.
- Leitura de `terraform_remote_state` exige acesso ao objeto inteiro do state; `read-only` significa permissoes de leitura sem escrita, nao filtragem por output. Revisar permissoes, isolamento de ambientes e ausencia de valores sensiveis no state antes de habilitar T022.

## 3. Contrato de segredos

| Segredo (nome lógico) | Dono/criação | Consumo | Observações |
| --- | --- | --- | --- |
| `garage-flow/{env}/database-app` | infra-database (container), bootstrap externo (valor e role) | aplicação via CSI/Pod Identity | credencial de aplicação por banco logico |
| `garage-flow/{env}/database-readonly` | infra-database (container), bootstrap externo (valor e grants) | function de autenticação CPF | **SELECT** apenas `customers.id`, `document_type`, `document_value`, `active`, provado em banco real |
| `garage-flow/{env}/jwt` | bootstrap manual fora de Terraform | aplicação ADMIN, authorizer | rotação coordenada; valor nunca em Terraform state/repositório |
| `garage-flow/{env}/jwt-customer` | bootstrap manual fora de Terraform | function de autenticação, authorizer e aplicação | segredo separado de ADMIN; valor nao entra no state |
| `garage-flow/{env}/integration` / `bootstrap-admin` | bootstrap manual fora de Terraform | aplicação | valores/roles por ambiente; bootstrap administrativo desligado apos uso |
| chaves Datadog | fora de versionamento (Secrets Manager/segredo K8s manual) | Datadog Agent | nunca commitar; ver `docs/operations/datadog-account.md` |

Regras: nenhum segredo em plaintext em variáveis Terraform, tfvars, workflows ou código; ARNs podem ser referenciados; toda credencial nova precisa de registro nesta tabela antes da implementação.

**Rede implementada em homologação:** o endpoint privado com DNS e SG é da plataforma;
o state de functions cria egress 443→endpoint, ingress 443 no SG do endpoint,
egress 5432→RDS e ingress 5432 no SG do banco. O state do banco só permite
ingress 5432 dos nodes. Essa conectividade foi exercida em AWS real e o CA
bundle oficial verificado foi empacotado/usado para TLS; T021/T045 estão concluídas.

## 4. Contrato de autenticação e claims JWT

### 4.1 Endpoint público de login (function de autenticação CPF)

- Rota: `POST /api/v1/auth/customer/token` (nome final no RFC-002), **pública** no API Gateway, rate-limited, sem exigir JWT prévio.
- Entrada: `{ "document": "<cpf-11-digitos>" }` — validação de formato/dígitos na function; CPF inválido é rejeitado **sem consultar banco**.
- Consulta: cliente existente **e ativo** via credencial read-only.
- Respostas: `200` com token; `401` genérica para inválido/inexistente/inativo (anti-enumeração); `429` sob rate limit; sem detalhes que diferenciem os casos de falha.
- Telemetria: logs/métricas sem CPF completo — no máximo hash truncado ou prefixo mascarado, conforme threat model T008.

### 4.2 Claims do JWT de cliente (CUSTOMER)

| Claim | Regra |
| --- | --- |
| `iss` | issuer próprio de cliente (ex.: `garage-flow-customer`), distinto do ADMIN |
| `aud` | audience da API (ex.: `garage-flow-api`) |
| `sub` | **identificador técnico do cliente (UUID)**, nunca o CPF |
| `roles` | `["CUSTOMER"]` |
| `exp`/`nbf`/`iat` | expiração curta (minutos), sem refresh token no MVP |
| sem CPF | o token **não carrega** CPF completo nem dados pessoais |

### 4.3 Validação em camadas

1. **API Gateway + Lambda authorizer**: valida assinatura, issuer, audience, expiração e papel exigido pela rota (`CUSTOMER` em rotas de cliente, `ADMIN` em rotas administrativas). O authorizer route-scoped ADMIN/CUSTOMER foi implementado no repositório de functions e exercido em homologação.
2. **Aplicação (defesa em profundidade)**: autorização por dono — o `sub` do token CUSTOMER só acessa recursos do próprio cliente; rotas administrativas continuam exigindo ADMIN. Compatibilidade dos tokens de tracking/aprovação existentes é tratada em `customer-token-migration.md` (T025).

## 5. Contrato de eventos de notificação (T075–T081)

| Item | Regra inicial |
| --- | --- |
| Produtor | aplicação, via transição do outbox `status_notifications` para publicação em fila/barramento (SNS/SQS ou EventBridge — decisão no RFC de notificações) |
| Payload | `orderId` (técnico), `status` novo, `occurredAt`, `recipient` (e-mail do cliente — somente no payload protegido da fila, nunca em logs), versão do evento |
| Consumidor | function de notificações com idempotência, retries e DLQ |
| Envio | serviço de e-mail gerenciado (ex.: Amazon SES) |
| Falhas | evento não se perde: DLQ + reprocessamento documentado; métricas `garage_flow_status_notifications_failed_total` por categoria |
| Convivência | outbox SMTP atual permanece até validação end-to-end; desligamento do SMTP direto é etapa posterior e explícita |

## 6. Ordem de deploy e dependências

```text
1. garage-flow-infra-kubernetes   (VPC/EKS/ECR/gateway — fundação de rede e plataforma)
2. garage-flow-infra-database     (RDS/secrets — depende de VPC/subnets/SGs de 1)
3. garage-flow-auth-lambda        (functions — depende de 1 para rede/endpoint e de 2 para banco/segredos)
4. garage-flow-infra-kubernetes   (ativar rota após output da function, sem recriar fundação)
5. garage-flow                    (aplicação — depende de 1–4 para deploy completo)
```

Regras:

- PRs executam somente `fmt/validate/plan`/testes — **nunca apply**; apply automático somente em `develop` (homologação) e `main` (produção) com environments/approvals.
- Homologação e produção compartilham cluster/RDS físicos com isolamento lógico: namespaces (`homologacao`/`producao` ou convenção única da T013), bancos lógicos/credenciais separados, secrets e tags `env` distintos.
- Nenhum pipeline pode alterar recursos fora do escopo do seu repositório/state.
- Reprovisionamento greenfield: não há state monolítico aproveitável confirmado; cada recurso será criado em exatamente um state novo via T029–T037, sem `state mv` do legado. Se backup antigo for localizado antes do primeiro apply, ele poderá ser usado somente para auditoria/inventário e prevenção de conflitos de nomes, mediante autorização explícita, e todo plan subsequente precisa estar sem destroy/recreate inesperado.

## 7. Convenção de tags e nomes (T013)

Detalhes e regras operacionais em `docs/architecture/phase-3-tagging.md`.

| Tag/nome | Valor |
| --- | --- |
| `project` / `Project` | `garage-flow` |
| `env` | `homologacao` \| `producao` (recursos compartilhados usam `shared` quando não houver como separar) |
| `service` (Datadog/telemetria) | `garage-flow` (app), `garage-flow-auth`, `garage-flow-notifications` |
| `version` | commit SHA/imagem/tag — nunca `latest` como identificação final |
| `owner` / `cost-center` | `garage-flow-team` / `fiap-soat` — aprovados em 2026-12-04; aplicar quando suportado |

## 8. Critérios de conformidade do contrato

- [ ] outputs listados existem e são consumidos somente pelos destinatários previstos;
- [ ] nenhum recurso duplicado entre states/repos (verificação em revisão de plan + inventário T029);
- [ ] nenhum segredo em plaintext em nenhum repositório;
- [ ] JWT CUSTOMER sem CPF; authorizer diferencia roles por rota;
- [ ] ordem de deploy respeitada pelas pipelines; dependência circular inexistente;
- [ ] isolamento lógico homolog/prod demonstrável (namespaces, bancos, secrets, tags).
