# Revisão final dos quatro repositórios contra o enunciado (T071)

**Data:** 2026-12-09. Fonte: `13SOAT - Fase 3 - Tech Challenge.pdf`.

| Requisito do enunciado | garage-flow | garage-flow-auth-lambda | garage-flow-infra-database | garage-flow-infra-kubernetes |
| --- | --- | --- | --- | --- |
| Código | Aplicação Kotlin/Spring | Lambdas Python | Terraform RDS | Terraform plataforma |
| CI/CD funcional | `ci.yml` + `cd.yml` (deploy via CodeBuild na VPC, validado) | `ci.yml` + `cd.yml` (apply homologação validado) | `ci.yml` + `cd.yml` (apply homologação validado) | `ci.yml` + `cd.yml` (apply homologação validado) |
| Deploy automático de homologação | `develop` → `homologacao` | `develop` | `develop` | `develop` |
| Produção | `main`, manual/aprovada, desligada | `workflow_dispatch` aprovado | `workflow_dispatch` aprovado (OIDC `producao`) | `workflow_dispatch` aprovado (OIDC `producao`) |
| Branch `main` protegida / PR obrigatório | sim (verificado por API e por push direto rejeitado) | sim | sim (push direto rejeitado em 2026-12-09) | sim |
| README: propósito, tecnologias, execução/deploy, diagrama, APIs | seção "Guia da fase 3" | idem | idem | idem |
| Dockerfile | sim | não se aplica (zip Lambda) | não se aplica | não se aplica |
| Swagger/Postman | `docs/api/openapi.json`, `garage-flow.postman_collection.json` | `docs/openapi-auth.yaml` | links para a API da aplicação | links para a API da aplicação |
| Diagramas de componentes e sequência | `docs/architecture/phase-3-components.md`, `phase-3-sequences.md` | referenciados | referenciados | referenciados |
| RFCs / ADRs | `docs/architecture/rfc`, `adr` (001–008) | — | — | — |
| Modelo ER e justificativa do banco | `docs/database/` | — | `docs/database-bootstrap.md`, `docs/backup-restore.md` | — |
| `soat-architecture` com acesso | `write` | `write` | `write` | `write` |

## Evidências de deploy ativo

- API Gateway de homologação: `https://r59jwsdf38.execute-api.us-east-2.amazonaws.com` (rotas ADMIN/CUSTOMER retornam 401 sem token; rate limit do login devolve 429 sob rajada; `/actuator/*` não é exposto).
- Cluster `garage-flow-shared` (EKS), RDS `garage-flow-shared-postgres`, Lambdas `garage-flow-homologacao-*` em `us-east-2`.

## Observações

- Os repositórios aparecem públicos na API do GitHub; o enunciado não exige repositório privado.
- Vídeo (T070) e link no PDF (T073) dependem de gravação pelo grupo.
