# ADRs — Architecture Decision Records do Garage Flow

ADRs registram decisões arquiteturais **permanentes** e suas consequências. Use o template em
[`000-template.md`](000-template.md) e numere sequencialmente (`001`, `002`, ...). Um ADR não é
reescrevido: se a decisão mudar, um novo ADR o substitui e o antigo é marcado como `substituído`.

## ADRs planejados da fase 3 (T062 da spec 004)

| Nº previsto | Decisão | Origem |
| --- | --- | --- |
| 001 | Monólito modular como arquitetura da aplicação | [aceito](001-monolito-modular.md) |
| 002 | Comunicação síncrona REST interna e eventos assíncronos para notificações | [aceito](002-comunicacao-rest-eventos.md) |
| 003 | Escalabilidade por HPA com envelope de capacidade controlado na homologação e Karpenter opcional futuro | [substituído por ADR-007](003-hpa-capacidade-controlada-homologacao.md), fase 3, T035/T047 |
| 004 | Autenticação administrativa por JWT HS256 e autenticação de cliente por CPF via function serverless | [aceito](004-autenticacao-admin-customer.md), RFC-002 |
| 005 | Separação de monorepo para quatro repositórios com reprovisionamento greenfield, sem duplicação de conteúdo nem de recursos entre states | [aceito](005-separacao-multirepo-greenfield.md), fase 3, RFC-003 |
| 006 | Datadog como plataforma de observabilidade com guardrails de custo | [aceito](006-datadog-observabilidade.md), RFC-005 |
| 007 | Cluster Autoscaler para capacidade elástica controlada da homologação | [aceito e validado em homologação](007-cluster-autoscaler-capacidade-homologacao.md), fase 3, T035/T047/FR-012 |
| 008 | Isolamento lógico compartilhado (EKS/RDS) entre homologação e produção | [aceito](008-isolamento-homologacao-producao-compartilhado.md), RFC-004, T048 |

ADRs de decisões já tomadas na fase 2 devem ser redigidos retroativamente com a data original
aproximada e referência às evidências (`docs/architecture/phase-2-*.md`), sem reescrever o passado.
