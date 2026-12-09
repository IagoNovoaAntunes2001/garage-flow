# Checklist de qualidade da especificação: fase 3 corporativa

**Data**: 2026-12-03
**Spec**: [../spec.md](../spec.md)

## Cobertura do enunciado

- [x] API Gateway mapeado.
- [x] Autenticação por CPF mapeada.
- [x] Function serverless/JWT mapeada.
- [x] Separação em quatro repositórios mapeada.
- [x] CI/CD por repositório mapeado.
- [x] Proteção de branches/PR mapeada.
- [x] Deploy automático de homologação/produção mapeado.
- [x] Banco gerenciado mapeado.
- [x] Kubernetes escalável mapeado.
- [x] Terraform provisionando infraestrutura mapeado.
- [x] Observabilidade/Datadog mapeada e delegada à spec 003.
- [x] Diagramas de componentes/sequência mapeados.
- [x] RFCs/ADRs mapeados.
- [x] Justificativa de banco/modelo relacional/ER mapeada.
- [x] READMEs, Swagger/Postman e Dockerfiles aplicáveis mapeados.
- [x] Vídeo final mapeado.
- [x] PDF no portal e acesso `soat-architecture` mapeados.

## Qualidade da especificação

- [x] Requisitos possuem evidência atual ou lacuna explícita no gap analysis.
- [x] Repositórios-alvo e conteúdo migrado foram inventariados.
- [x] Riscos de Terraform state foram registrados.
- [x] Tarefas possuem IDs sequenciais T001–T081, incluindo o bloco de notificações serverless.
- [x] Tarefas sensíveis exigem autorização explícita.
- [x] Não há segredos intencionais nos artefatos.
- [x] A spec 003 permanece como filha detalhada de observabilidade, sem duplicar suas 51 tarefas.

## Decisões confirmadas pelo responsável em 2026-12-03

- [x] Nomes dos repositórios seguem o padrão proposto; visibilidade pública conforme repo atual; divisão por escopo sem duplicação.
- [x] `develop`=homologação e `main`=produção.
- [x] `garage-flow` permanece como repositório da aplicação.
- [x] Isolamento lógico compartilhado de homologação/produção (mesmo cluster/RDS físico).
- [x] Autenticação: API Gateway + Lambda authorizer, function serverless gera o JWT.
- [x] Notificações serão implementadas serverless (T075–T081).
- [x] Migração dos recursos existentes sem duplicar recursos entre states/repos.

## Ainda pendente (não bloqueante)

- [x] Canal de alertas Datadog (monitores notificam o e-mail do responsável) e custos Datadog consolidados em `docs/operations/phase-3-cost-retrospective.md` (uso estimado da organização compartilhada).
- [x] Inventário detalhado de recursos do reprovisionamento greenfield produzido em T029 (`state-inventory.md` dos repositórios de infraestrutura).
