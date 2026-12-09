# Roteiro do vídeo da fase 3 (T069) — até 15 minutos

**Regras:** dados sintéticos apenas; não exibir tokens, CPF completo, e-mails, ARNs de segredo, chaves Datadog nem
saída de `kubectl get secret`. Gravar com o ambiente de homologação ativo e validado antes (ver `phase-3-temporary-demo-plan.md`).
Publicar como público ou não listado e registrar o link em `docs/submission/` (T070).

| Tempo | Bloco | O que mostrar | Evidência/fonte |
| --- | --- | --- | --- |
| 0:00–1:30 | Visão geral | Problema da oficina, os quatro repositórios, diagrama de componentes | `docs/architecture/phase-3-components.md` |
| 1:30–3:30 | Autenticação | `POST /auth/customer/token` com CPF sintético (200 e 401 genérico); rota admin sem token negada pelo authorizer; claims sem CPF | `phase-3-sequences.md`, `docs/security/cpf-auth-threat-model.md` |
| 3:30–6:30 | Pipeline CI/CD | PR com CI (build, testes, Kover, scan) e plan Terraform sem destroy; merge em `develop` aciona deploy de homologação; produção manual com aprovação | `docs/operations/cicd.md`, GitHub Actions |
| 6:30–8:30 | Deploy | Imagem no ECR, rollout no EKS, HPA e Cluster Autoscaler (2 para 3 réplicas), pods saudáveis | `docs/architecture/adr/007-*.md` |
| 8:30–11:30 | APIs protegidas | Coleção Postman: criar cliente/veículo/OS (ADMIN), consultar como CUSTOMER, aprovação do orçamento, tracking | `docs/api/garage-flow.postman_collection.json` |
| 11:30–13:00 | Notificações | Mudança de status gera evento, fila SQS, Lambda e e-mail (SES); DLQ e idempotência citadas | `docs/operations/notifications.md` |
| 13:00–14:30 | Observabilidade | Dashboard Datadog, logs correlacionados, trace de uma requisição, métricas de negócio | `docs/operations/observability-validation.md` |
| 14:30–15:00 | Encerramento | Banco (RDS/modelo ER), custos e desligamento, links dos repositórios | `docs/database/`, T074 |

## Checklist antes de gravar

1. Pipelines ativados e uma mudança pequena executada de ponta a ponta (T044); caso contrário, mostrar os runs de PR e explicar o gate.
2. Homologação saudável (`2/2` pods), DLQ conhecida (5 mensagens inválidas preservadas) e Datadog recebendo dados.
3. Variáveis da coleção Postman preenchidas localmente e tokens recém-emitidos (expiração curta).
4. Janela de custo definida e plano de desligamento pronto para depois da gravação.
5. Conferir o enunciado: autenticação, pipeline, deploy, APIs protegidas, dashboard, logs e traces cobertos dentro de 15 minutos.
