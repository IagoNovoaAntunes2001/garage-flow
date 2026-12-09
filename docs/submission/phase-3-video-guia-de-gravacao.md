# Guia de gravação do vídeo da fase 3 (até 15 min)

Complementa `phase-3-video-script.md`. Regras: dados sintéticos; não mostrar tokens, senha do admin, CPF completo, e-mails, ARNs de segredo nem chaves do Datadog. Publicar como público ou não listado e registrar o link (T070/T073).

## 1. Antes de gravar (15 min, fora do vídeo)

1. **Gerar dados para os dashboards.** O dashboard "Ordens de serviço" está sem dados nas últimas 24 h. No Postman (coleção `docs/api/garage-flow.postman_collection.json`, `baseUrl` = `https://r59jwsdf38.execute-api.us-east-2.amazonaws.com`):
   1. `Admin token`.
   2. Criar cliente, veículo e serviço (se ainda não houver cliente sintético) e `POST service-orders`.
   3. Avançar: `diagnosis/start` → `quotation/request-approval` → aprovar (rota `customer-approvals/{id}/approve`) → `execution/start` → `finish` → `delivery`.
   4. Repetir 2 a 3 OS com pausas curtas, para aparecerem volume diário, transições e tempo médio por status (Diagnóstico, Execução, Finalização).
2. Gerar tráfego leve de leitura (`GET admin/service-orders`, `GET admin/customers`) por 1 a 2 min para latência, CPU e memória.
3. Deixar abas abertas (seção 3) e o Postman com `adminToken` e `customerToken` recém-emitidos (expiração curta). Variáveis do Postman não devem aparecer na tela.
4. Conferir homologação saudável: no GitHub, último deploy verde; no Datadog, os dois dashboards com `env=homologacao`.
5. **Cuidado com o rate limit:** `POST /auth/customer/token` aceita 1 req/s (burst 2). Não repita o login mais de 2 vezes seguidas; excesso devolve 429.
6. Opcional: abrir um PR trivial no `garage-flow` (ex.: mudança de uma linha de doc) 10 min antes para mostrar um run de CI em andamento. O build leva ~5 min e o deploy ~4 min, então para o deploy completo use a execução já concluída (links abaixo).

## 2. Roteiro por minuto

| Tempo | Bloco | O que mostrar | O que dizer |
| --- | --- | --- | --- |
| 0:00–1:30 | Visão geral | Os 4 repositórios (seção 3) e `docs/architecture/phase-3-components.md` (diagrama de componentes) | Oficina com múltiplas unidades; quatro repos; EKS + RDS + API Gateway + Lambdas + Datadog; homologação (`develop`) e produção (`main`) no mesmo cluster com isolamento lógico (ADR-008) |
| 1:30–3:30 | Autenticação por CPF | Postman: `Customer token` com CPF sintético (200 e JWT) e CPF inexistente (401 genérico, sem enumeração); `GET admin/customers` sem token (401) e com token CUSTOMER (negado); `docs/architecture/phase-3-sequences.md` | Lambda valida CPF, consulta cliente read-only, emite JWT sem CPF nas claims; authorizer do gateway protege ADMIN/CUSTOMER |
| 3:30–6:30 | Pipeline CI/CD | `garage-flow` → Actions: run de `Build and test` (build, testes, Kover, Trivy) e PR com `branch-policy`; em `garage-flow-infra-kubernetes`, um PR com job `plan` (role somente leitura via OIDC) e `check_plan` sem destroy; mostrar proteção de branch (Settings → Branches) | PR obrigatório, `main`/`develop` protegidas, plan em PR, apply automático em `develop` |
| 6:30–9:00 | Deploy automatizado | Run de `Deploy application` concluído (build/scan/push no ECR → CodeBuild na VPC → rollout); na run de produção, a pausa no environment `producao` aguardando aprovação; Deployment 2/2 em homologação e 1/1 em produção | Deploy por pipeline, rollback automático, aprovação manual para produção, kubectl roda dentro da VPC porque o endpoint do EKS é restrito |
| 9:00–11:30 | APIs protegidas | Postman: criar OS e avançar status (ADMIN); `GET customer/service-orders` (CUSTOMER); `tracking`; mostrar `openapi.json`/Postman e o authorizer devolvendo 401/403 | Rotas protegidas por papel; Swagger/Postman no repositório |
| 11:30–12:30 | Notificações | Evento de status → fila SQS FIFO → Lambda → SES (sandbox), DLQ e idempotência (`docs/operations/notifications.md`) | Notificação serverless, retries e DLQ |
| 12:30–14:30 | Datadog ao vivo | Dashboards "Operação" e "Ordens de serviço" (seção 3), monitores, logs com `correlationId`, trace da mesma requisição | Latência p95, CPU/memória e HPA, erros 5xx, uptime/healthchecks, alertas de falha de OS; logs JSON com correlação; trace do request |
| 14:30–15:00 | Encerramento | `docs/operations/phase-3-cost-retrospective.md`, `docs/database/er-diagram.md`, RFCs/ADRs e `soat-architecture` com acesso | Custos, reprovisionamento, modelo ER e documentação |

**Demonstração de logs e traces com correlação (12:30–14:30):** no Postman, envie uma requisição autenticada com o cabeçalho `X-Correlation-ID: video-demo-0001`. No Datadog:
- Logs: `service:garage-flow env:homologacao correlationId:video-demo-0001`.
- Traces: `service:garage-flow env:homologacao correlation_id:video-demo-0001`.
- Abra o log e use o link "View trace" para mostrar a correlação log ↔ trace.

## 3. Links para gravar

### Repositórios
- Aplicação: https://github.com/IagoNovoaAntunes2001/garage-flow
- Lambda: https://github.com/IagoNovoaAntunes2001/garage-flow-auth-lambda
- Infra banco: https://github.com/IagoNovoaAntunes2001/garage-flow-infra-database
- Infra Kubernetes: https://github.com/IagoNovoaAntunes2001/garage-flow-infra-kubernetes

### Documentação (no `main` do `garage-flow`)
- Componentes: https://github.com/IagoNovoaAntunes2001/garage-flow/blob/main/docs/architecture/phase-3-components.md
- Sequências: https://github.com/IagoNovoaAntunes2001/garage-flow/blob/main/docs/architecture/phase-3-sequences.md
- Fluxo de rede: `docs/architecture/phase-3-network-flow.html` (abrir localmente no navegador)
- RFCs: https://github.com/IagoNovoaAntunes2001/garage-flow/tree/main/docs/architecture/rfc
- ADRs: https://github.com/IagoNovoaAntunes2001/garage-flow/tree/main/docs/architecture/adr
- Modelo ER: https://github.com/IagoNovoaAntunes2001/garage-flow/blob/main/docs/database/er-diagram.md
- OpenAPI/Postman: https://github.com/IagoNovoaAntunes2001/garage-flow/tree/main/docs/api
- CI/CD: https://github.com/IagoNovoaAntunes2001/garage-flow/blob/main/docs/operations/cicd.md
- Validação final: https://github.com/IagoNovoaAntunes2001/garage-flow/blob/main/docs/operations/phase-3-final-validation.md
- Custos: https://github.com/IagoNovoaAntunes2001/garage-flow/blob/main/docs/operations/phase-3-cost-retrospective.md
- Revisão contra o enunciado: https://github.com/IagoNovoaAntunes2001/garage-flow/blob/main/docs/submission/phase-3-repo-review.md

### Execuções de pipeline já concluídas
- Deploy da aplicação em homologação: https://github.com/IagoNovoaAntunes2001/garage-flow/actions/runs/48371979467
- Deploy de produção (com aprovação): https://github.com/IagoNovoaAntunes2001/garage-flow/actions/runs/48368925610
- Apply de banco: https://github.com/IagoNovoaAntunes2001/garage-flow-infra-database/actions/runs/48371310199
- Apply de Kubernetes: https://github.com/IagoNovoaAntunes2001/garage-flow-infra-kubernetes/actions/runs/48371318690
- Apply da Lambda: https://github.com/IagoNovoaAntunes2001/garage-flow-auth-lambda/actions/runs/48371303749
- Todas as execuções da aplicação: https://github.com/IagoNovoaAntunes2001/garage-flow/actions

### Datadog (organização `dossiverde`, filtro `env:homologacao`)
- Dashboard Operação: https://app.datadoghq.com/dashboard/4i5-cy6-etf/garage-flow--operao?tpl_var_env=homologacao&tpl_var_service=garage-flow
- Dashboard Ordens de serviço: https://app.datadoghq.com/dashboard/ixm-ed8-7th/garage-flow--ordens-de-servio?tpl_var_env=homologacao&tpl_var_service=garage-flow
- Monitores: https://app.datadoghq.com/monitors/manage?q=%22Garage%20Flow%22
- Logs: https://app.datadoghq.com/logs?query=service%3Agarage-flow%20env%3Ahomologacao
- Traces: https://app.datadoghq.com/apm/traces?query=service%3Agarage-flow%20env%3Ahomologacao
- Para mostrar produção, troque `env:homologacao` por `env:producao` (telemetria já chega).

### Endpoints
- API Gateway (homologação): `https://r59jwsdf38.execute-api.us-east-2.amazonaws.com`
  - login: `POST /api/v1/auth/customer/token`
  - protegidas: `/api/v1/admin/**` (ADMIN), `/api/v1/customer/**` (CUSTOMER)
- Produção: namespace `producao` no mesmo cluster, acesso interno (sem gateway público).

## 4. O que cada dashboard cobre (para citar)

- **Operação:** latência p50/p95, tráfego, taxa de 5xx, CPU e memória versus request/limit, réplicas do HPA, restarts, uptime/healthchecks. Widgets de RDS/API Gateway/Lambda dependem da integração AWS-Datadog, mantida manual (lacuna documentada).
- **Ordens de serviço:** volume diário de OS, transições de status, tempo médio por status (Diagnóstico, Execução, Finalização), decisões externas, notificações e erros de integração.
- **Monitores (9):** 5xx, latência p95, CPU, memória, restarts, ausência de telemetria, erros de integração, falha de notificação (lease expirado e entrega).

## 5. Se algo não aparecer

- Dashboard "Ordens de serviço" vazio: refaça a seção 1 (tempo selecionado ≥ "Past 4 hours").
- Monitor de memória pode estar em `Warn`: mostre como exemplo de alerta ativo (`docs/operations/runbook-application-health.md`).
- 429 no login: aguarde 2 s e repita uma vez.
- Sem acesso ao cluster pelo `kubectl`: a identidade pessoal não tem access entry no EKS; mostre pods/deployments pelo Datadog (Kubernetes) ou pelos logs do run de deploy.

## 6. Depois de gravar

1. Publicar no YouTube/Vimeo (público ou não listado), duração ≤ 15 min.
2. Me passar o link para eu regenerar `docs/submission/phase-3-submission.pdf`, registrar em `docs/submission/` e fechar T070 e T073.
