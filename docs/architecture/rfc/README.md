# RFCs — Requests for Comments do Garage Flow

RFCs discutem mudanças arquiteturais relevantes **antes** da implementação. Use o template em
[`000-template.md`](000-template.md) e numere sequencialmente (`001`, `002`, ...). Quando a decisão
é permanente, consolide o desfecho em um ADR em `../adr/`.

## Numeração e ciclo de vida

1. Copie `000-template.md` para `NNN-<slug>.md` com o próximo número livre.
2. Abra como **rascunho** e circule para revisão (PR é o canal de revisão).
3. Ao ser aprovada/rejeitada, atualize o status e preencha o desfecho.
4. Se aprovada e permanente, crie o ADR correspondente e referencie-o no RFC.

## RFCs planejados da fase 3 (T061 da spec 004)

| Nº previsto | Tema | Status |
| --- | --- | --- |
| 001 | Arquitetura de nuvem da fase 3 (API Gateway + Lambda + EKS + RDS + Datadog) | [aprovada](001-arquitetura-nuvem.md) |
| 002 | Autenticação de cliente por CPF com function serverless e JWT | [aprovada](002-autenticacao-cpf-jwt.md) |
| 003 | Separação do monorepo em quatro repositórios com reprovisionamento greenfield | [aprovada](003-separacao-repositorios-reprovisionamento.md) |
| 004 | Estratégia de ambientes: `develop`=homologação, `main`=produção, isolamento lógico compartilhado | [aprovada](004-estrategia-ambientes.md) |
| 005 | Observabilidade Datadog: conta compartilhada, guardrails de custo e cardinalidade | [aprovada](005-observabilidade-datadog.md) |
| 006 | Notificações serverless (eventos + function + serviço de e-mail gerenciado) | [em revisão](006-notificacoes-serverless.md) |

Os conteúdos devem referenciar as decisões já confirmadas em 2026-12-03 registradas em
`specs/004-fase-3-corporativa/plan.md` (D1–D7) sem reabri-las.
