# Garage Flow

Garage Flow is an automotive repair shop management API built with Kotlin, Spring Boot, Domain-Driven
Design, and PostgreSQL. The Phase 1 MVP replaces manual notes and spreadsheets with traceable management of
customers, vehicles, services, inventory, ServiceOrders, quotations, approvals, tracking, and execution
metrics.

## Development workflow

Development follows a lightweight Git Flow model integrated with the Spec Kit roadmap:

- `main` contains stable deliverables and `develop` is the integration branch.
- Capability branches originate from an updated `develop` and return through reviewed pull requests.
- Successful CI is required for pull requests; once AWS deployment is enabled, publishing a release to `main`
  starts deployment only after that commit's build, tests, and image scan succeed. `develop` does not deploy.
- Work is grouped by cohesive capabilities such as `feature/customer-management`; there is no branch per
  individual task.
- Behavioral work is test-first. A task is checked in `tasks.md` only after its required validation passes.
- Every branch runs focused tests, the broader test suite where practical, and `./gradlew build` before push.
- Commits follow Conventional Commits and pull requests record tasks, changes, validation, decisions, and
  unresolved issues.
- The implementation coordinator opens the pull request and stops. It never merges its own PR or starts the
  next roadmap branch before a developer confirms the merge.
- Force pushes, destructive cleanup, automatic merges, tags, and releases are prohibited unless explicitly
  authorized.

The complete operational sequence, branch roadmap, release flow, hotfix flow, commit conventions, branch
protection expectations, and automation safety rules are documented in
[Version Control and Implementation Workflow](docs/development/git-workflow.md).

## Current implementation roadmap

Completed work is tracked in
[Spec Kit tasks](specs/001-repair-shop-mvp/tasks.md). The roadmap progresses through Kotlin migration,
project foundation, authentication, customer and vehicle management, catalog, inventory, ServiceOrder and
approval workflows, tracking, metrics, API quality, testing, operations, documentation, security analysis,
and finally `release/1.0.0`.

Phase 2 work is tracked separately in [the Phase 2 task list](specs/002-evolucao-fase-2/tasks.md).
It adds prioritized service-order queries, external quotation decisions, optional status notifications,
Kubernetes, Terraform, and deployment automation. The AWS environment and delivery workflow were
provisioned and validated during Phase 2; that environment was later removed for cost reasons. The
submission video remains an external delivery step.

Karpenter can add and consolidate EKS worker nodes alongside the pod-level HPA; its setup,
limits, security tradeoffs, demonstration, and cleanup are described in
[Phase 2 Karpenter](docs/architecture/phase-2-karpenter.md).

## Technology baseline

- Kotlin targeting JVM 17
- Spring Boot 4.x with Spring Web MVC, Data JPA, Security, and JWT resource server
- PostgreSQL with Flyway migrations
- JUnit 5 and PostgreSQL Testcontainers
- Gradle and Kover
- Docker and Docker Compose in the operational roadmap

## Business scope

The backend manages customers, vehicles, catalog services, inventory parts/supplies, ServiceOrders,
quotations, customer approvals, restricted tracking, and execution-time metrics. Phase 1 excludes frontend,
mobile, payment, scheduling, microservices, brokers, Kubernetes, and cloud infrastructure.

## Architecture

The application is a Kotlin/JVM 17 Spring Boot modular monolith. Packages are organized by business
capability and layered into domain, application, infrastructure, and api responsibilities. Domain code does
not depend on Spring MVC, Spring Security, JWT, JPA, PostgreSQL, Swagger, or Docker.

PostgreSQL is used because the MVP has strongly related transactional data across Customers, Vehicles,
Services, Parts/Supplies, Inventory, ServiceOrders, Quotations, Approvals, and lifecycle history. Flyway is
the schema source of truth and Hibernate validates the schema.

## Local execution

Required environment variables:

```sh
DATABASE_URL=jdbc:postgresql://localhost:5432/garage_flow
DATABASE_USERNAME=garage_flow
DATABASE_PASSWORD=garage_flow
JWT_SECRET=change-me-to-at-least-32-characters
ADMIN_BOOTSTRAP_ENABLED=true
ADMIN_USERNAME=admin
ADMIN_PASSWORD=change-me-admin-password
```

Run tests:

```sh
./gradlew clean test
./gradlew build
```

Run with Docker Compose:

```sh
cp .env.example .env
docker compose up --build
```

Swagger UI is available in the `local` profile at `/swagger-ui.html`. Health is available at
`/actuator/health`.

## Authentication

Administrative endpoints under `/api/v1/admin/**` require a Bearer JWT from `POST /api/v1/auth/token`.
Customer approval and tracking endpoints use the `X-Service-Order-Token` header and expose only restricted
ServiceOrder information.

External quotation decisions use `POST /api/v1/integrations/quotation-decisions` with an
`X-Integration-Token` matching `QUOTATION_INTEGRATION_SECRET` (at least 32 characters). An empty secret
disables access. Use TLS for exposed endpoints. Configure the secret outside version control. The
administrative order list defaults to open orders sorted by status and age; an explicit status filter
allows historical queries.

Status notifications are queued transactionally. E-mail is an optional external channel, not a business API;
the AWS demonstration leaves `NOTIFICATIONS_ENABLED=false` because the team handles communication outside
the API. To validate the adapter locally, set `NOTIFICATIONS_ENABLED=true` and use the Mailpit instance from
Compose at `http://localhost:8025`. A customer
without an email produces a failed notification for investigation. SMTP delivery is at least once, so a
retry after a delivery confirmation failure can duplicate a message.
The worker attempts delivery at most five times, then retains the notification as `FAILED`; operators must
investigate and explicitly requeue it after correcting the cause. Logs identify the notification and error
type without exposing its recipient or message. The mail server's availability does not make the API health
check fail; monitor failed or pending records separately.

## Phase 3 temporary AWS homologation

The temporary AWS homologation path was executed after the historical Phase 2 resources described below:
private RDS/TLS, CPF login Lambda, route-scoped authorizer, API Gateway routes, EKS workload identity,
Secrets Store CSI, hardened Kubernetes deployment, and the main end-to-end customer/admin flow were validated
with synthetic data. Production, serverless notifications, automatic CD, and real-EKS Datadog validation remain
pending. Use `docs/operations/phase-3-requirements-de-para.md` as the current operational source of truth.

The versioned Kubernetes manifests intentionally use non-resolvable placeholders for the immutable image,
image tag, and private RDS hostname. Render a temporary local copy without editing the versioned files:

```sh
GARAGE_FLOW_IMAGE='<immutable-image-reference>' \
GARAGE_FLOW_IMAGE_TAG='<image-tag-or-version>' \
GARAGE_FLOW_DATABASE_HOST='<private-rds-hostname>' \
scripts/render-k8s-manifests.sh /tmp/garage-flow-k8s-rendered
```

The script only copies and substitutes manifests; it does not access AWS or Kubernetes. Any apply/deploy still
requires an explicit operational checkpoint.

## Phase 2 infrastructure

[Architecture and deployment flow](docs/architecture/phase-2-proposed.md) describe the modular application,
API Gateway, Lambda authorizer, EKS, RDS, and GitHub Actions runners designed for AWS and validated in
Phase 2. The original AWS resources are not currently active. The
[Infrastructure transition notes](infra/README.md) point to the extracted Terraform repositories;
[Kubernetes manifests](k8s/) include the application and HPA. The [Karpenter guide](docs/architecture/phase-2-karpenter.md)
records a successful node scale-up and consolidation test. Application credentials are read directly from
AWS Secrets Manager through EKS Pod Identity and the Secrets Store CSI Driver; GitHub does not hold their
values. The demonstration video and final submission remain external delivery steps. The
[complete OpenAPI specification](docs/api/openapi.json) is generated from the current application and can
be imported into Postman or a compatible client. Swagger UI and the live specification are available locally
at `/swagger-ui.html` and `/v3/api-docs`.

## Phase 3 observability (Datadog)

Phase 3 adds structured JSON logs, correlation IDs, Prometheus/Micrometer metrics, Kubernetes and
Datadog Agent configuration, Java tracing, dashboards, alerts, runbooks, and validation evidence without
changing the ServiceOrder business workflow. Versioned definitions live in `observability/datadog/`; the
operational runbooks and evidence live in `docs/operations/` and `docs/submission/`.

Current validation status:

- The implementation was validated locally in Docker and in the disposable kind cluster
  `garage-flow-obs` (kubectl context `kind-garage-flow-obs`) with `env=homologacao`,
  `service=garage-flow`, and `version=obs-validation-20261203`.
- This validation does **not** prove behavior in real AWS/EKS. The original Phase 2 AWS project was removed
  for cost reasons; in the new temporary homologation, Datadog/RDS/API Gateway/Lambda visibility remains a
  documented gap until the agent/admission controller and AWS integrations are installed and validated.
- The applied Datadog resources use the shared organization only through the `Garage Flow —` prefix and
  `project:garage-flow`/`service:garage-flow` tags. DossiVerde resources are out of scope and must not be
  modified.
- Dashboard definitions and applied IDs are documented in
  [Datadog dashboards](docs/operations/datadog-dashboards.md). Monitor definitions are in
  `observability/datadog/monitors.json`; recipients/secrets are intentionally not versioned.
- Detailed evidence is consolidated in [observability validation](docs/operations/observability-validation.md)
  and [phase 3 observability evidence](docs/submission/observabilidade-fase-3.md).

Local observability verification, without Datadog credentials:

```sh
./gradlew clean test
./gradlew build koverVerify
cp -n .env.example .env
docker compose up --build -d

curl -i -X POST \
  -H 'Content-Type: application/json' \
  -H 'X-Correlation-ID: obs-local-001' \
  -d '{}' \
  http://localhost:8080/api/v1/auth/token

curl -fsS http://localhost:8081/actuator/prometheus >/dev/null
test "$(curl -sS -o /dev/null -w '%{http_code}' http://localhost:8080/actuator/prometheus)" = "404"
docker compose down
```

The application port is `8080`; the management port is `8081`. `/actuator/prometheus` and health probes are
intentionally available only on the management port. `docker compose down` stops the local stack without
deleting the `postgres-data` volume; do not use `docker compose down -v` unless the local data may be
discarded.

External operations require explicit authorization immediately before execution:

- installing the Datadog Agent requires cluster-wide permissions for a DaemonSet, ClusterRoles,
  ClusterRoleBindings, webhooks, and the external API-key secret;
- applying or reconciling dashboards/monitors requires Datadog API/application keys supplied outside the
  repository and is restricted to resources prefixed with `Garage Flow —` or tagged `project:garage-flow`;
- AWS-Datadog integration is manual and outside the Terraform MVP; do not create AWS infrastructure or
  integration roles without a new cost/security review.

Cost and cardinality controls are documented in
[Datadog cost and cardinality review](docs/operations/datadog-cost-cardinality-review.md). Datadog logs,
spans, hosts, containers, and custom metrics may generate cost independently of AWS. To disable collection
safely, preserve evidence first, disable test traffic/notifications, remove the workload instrumentation or
Helm release as described in [Datadog Agent installation](docs/operations/datadog-agent-install.md), and only
then consider removing dashboards/monitors or the disposable cluster with explicit authorization. Never use
bulk deletion by prefix and never remove DossiVerde resources.

## ServiceOrder lifecycle

`RECEIVED -> IN_DIAGNOSIS -> AWAITING_APPROVAL -> IN_EXECUTION -> FINISHED -> DELIVERED`.

Additional repairs can move an executing order back to `AWAITING_APPROVAL` and require a new customer
approval before execution resumes.

## Documentation

- [Architecture](docs/architecture/architecture-overview.md)
- [System Context](docs/architecture/system-context.md)
- [Modular Monolith](docs/architecture/modular-monolith.md)
- [ServiceOrder Lifecycle](docs/architecture/service-order-lifecycle.md)
- [Ubiquitous Language](docs/ddd/ubiquitous-language.md)
- [Aggregates](docs/ddd/aggregates.md)
- [Domain Model](docs/ddd/domain-model.md)
- [ServiceOrder Event Storming](docs/ddd/event-storming-service-order.md)
- [Inventory Event Storming](docs/ddd/event-storming-inventory.md)
- [Vulnerability Report](docs/security/vulnerability-report.md)
- [Phase 2 validation and remaining work](docs/submission/phase-2-validation.md)
- [Phase 2 submission template](docs/submission/phase-2-submission-template.md)
- [Phase 1 Submission Checklist](docs/submission/checklist.md)

## Phase 3 overview

Purpose: API for an automotive repair shop (customers, vehicles, catalog, inventory, service orders, quotations,
approvals, tracking) running on AWS behind API Gateway with CPF-based customer login and JWT-protected routes.

| Repository | Responsibility |
| --- | --- |
| [`garage-flow`](.) | Kotlin application, Dockerfile, migrations, Kubernetes manifests, central docs |
| `garage-flow-auth-lambda` | CPF login Lambda, route authorizer, serverless notifications |
| `garage-flow-infra-kubernetes` | VPC, EKS, ECR, API Gateway, Terraform state backend, deploy roles |
| `garage-flow-infra-database` | RDS PostgreSQL, secrets containers, database guardrails |

- Architecture: [components](docs/architecture/phase-3-components.md), [sequences](docs/architecture/phase-3-sequences.md),
  [RFCs](docs/architecture/rfc/README.md), [ADRs](docs/architecture/adr/README.md),
  [data model](docs/database/relational-model.md) and [ER diagram](docs/database/er-diagram.md).
- API contract: [OpenAPI (Swagger/Postman import)](docs/api/openapi.json); the CPF login contract is in
  `garage-flow-auth-lambda/docs/openapi-auth.yaml`.
- Docker: `docker build -t garage-flow .` (local run via `docker compose up --build`, see above).
- CI/CD: PRs run build, tests, coverage and image scan (`ci.yml`); pushes to `develop` deploy homologation and `main`
  production through `cd.yml` with GitHub OIDC, disabled until enabled by variable. See
  [CI/CD](docs/operations/cicd.md) and [environment contract](docs/operations/phase-3-environment-contract.md).
- Observability: Datadog logs, traces, metrics and dashboards ([validation](docs/operations/observability-validation.md)).

## Guia da fase 3 (entrega)

**Propósito:** API da oficina (monólito modular em Kotlin/Spring Boot) executando em Kubernetes (EKS), atrás do API Gateway, com autenticação JWT e observabilidade Datadog.

**Tecnologias:** Kotlin, Spring Boot, PostgreSQL (RDS), Docker, Kubernetes (HPA 2–3 réplicas, PDB, Cluster Autoscaler), GitHub Actions, AWS CodeBuild (deploy dentro da VPC), Datadog.

**Execução local:** `docker compose up` (ver seções acima). **Deploy:** push em `develop` executa `Build and test`; ao concluir, `cd.yml` publica a imagem no ECR e aciona o CodeBuild dentro da VPC, que renderiza e aplica `k8s/` em `homologacao` com rollback automático. Produção é manual, com aprovação (ver `docs/operations/cicd.md`).

**Diagrama deste repositório:**

```mermaid
flowchart LR
  Dev[PR/merge em develop] --> CI[GitHub Actions: build, testes, Trivy]
  CI --> ECR[(ECR)]
  CI --> CB[CodeBuild na VPC]
  CB -->|kubectl apply| EKS[EKS: Deployment garage-flow + HPA + PDB]
  EKS --> RDS[(RDS PostgreSQL)]
  EKS --> DD[Datadog]
  GW[API Gateway] --> NLB[NLB interno] --> EKS
```

**APIs:** [OpenAPI](https://github.com/IagoNovoaAntunes2001/garage-flow/blob/main/docs/api/openapi.json) · [Postman](https://github.com/IagoNovoaAntunes2001/garage-flow/blob/main/docs/api/garage-flow.postman_collection.json) · [guia](https://github.com/IagoNovoaAntunes2001/garage-flow/blob/main/docs/api/README.md).

### Vídeo de demonstração (fase 3)

**[https://youtu.be/ekeHmbFtw4g](https://youtu.be/ekeHmbFtw4g)** — autenticação por CPF, pipeline CI/CD, deploy, APIs protegidas, dashboards, logs e traces.

### Deploys ativos (2026-12-09)

- **Homologação:** API Gateway `https://r59jwsdf38.execute-api.us-east-2.amazonaws.com` (rotas protegidas retornam 401 sem token). Namespace `homologacao` no EKS `garage-flow-shared` (2 réplicas, HPA 2–3).
- **Produção:** namespace `producao` no mesmo cluster (1 réplica, acesso interno ao cluster; sem exposição pública por decisão de custo, ver `docs/operations/phase-3-final-validation.md`).
