# Plano de implementação: Fase 3 corporativa do Garage Flow

**Data**: 2026-12-03
**Especificação**: [spec.md](spec.md)
**Gap analysis**: [gap-analysis.md](gap-analysis.md)
**Inventário de repositórios**: [repo-inventory.md](repo-inventory.md)

## Resumo

Transformar o monorepo atual em quatro repositórios exigidos pelo enunciado, reprovisionando os recursos AWS/Terraform em estratégia greenfield porque a infraestrutura antiga foi removida antes da separação, implementar autenticação de cliente por CPF via function serverless, completar observabilidade Datadog e produzir documentação/evidências finais.

Este plano é de programa. Nenhuma criação de repositório, alteração de branch protection, deploy, criação/alteração de Terraform state ou mudança AWS deve ocorrer sem autorização explícita.

**Atualização 2026-12-04:** a premissa original de migrar recursos existentes foi invalidada pela remoção prévia da infraestrutura AWS e pela ausência de backup aproveitável do state. O plano vigente é greenfield, com inventário documental dos arquivos antigos somente como referência e checkpoints antes de qualquer apply.

## Decisões de desenho propostas

### D1. Convenção de ambientes — CONFIRMADA

`develop` é a branch de homologação e `main` é a branch de produção, preservando o GitFlow já adotado. As pipelines devem deixar essa correspondência explícita.

### D2. Repositório da aplicação — CONFIRMADA

O repositório atual `garage-flow` continua sendo o repositório da aplicação principal. Os diretórios de infraestrutura serão extraídos depois que os novos repos e states estiverem validados. Isso evita perda do histórico principal e reduz risco de reescrever branches públicas.

### D3. Repositórios novos — CONFIRMADA

`garage-flow-auth-lambda`, `garage-flow-infra-kubernetes` e `garage-flow-infra-database` serão criados limpos, com README/ADRs e referência ao commit de origem. Visibilidade segue o padrão do repositório atual (pública). Cada repositório recebe apenas o conteúdo do seu escopo — **sem duplicar código/infra entre repositórios**: o que migra para um repo sai do monorepo após validação.

### D4. Estratégia econômica de homologação/produção

CONFIRMADA: compartilhar o mesmo cluster EKS e a mesma instância RDS física, isolando homologação e produção por namespaces, bancos lógicos/credenciais, tags, segredos e pipelines. Essa decisão reduz custo, mas também reduz isolamento; o trade-off foi aceito para o contexto acadêmico.

### D5. Autenticação CPF — CONFIRMADA

Arquitetura confirmada: **API Gateway + Lambda authorizer**, com function serverless gerando o token. Ou seja:

1. endpoint público de autenticação invoca a function que recebe CPF, valida formato/dígitos, consulta cliente ativo no banco e emite JWT com subject técnico, roles/escopos controlados, issuer/audience próprios e expiração curta;
2. o Lambda authorizer do gateway (evolução do authorizer atual da fase 2) valida o JWT nas rotas protegidas, aceitando CUSTOMER além de ADMIN conforme a rota;
3. a aplicação mantém defesa em profundidade validando autorização por dono;
4. telemetria sem expor CPF completo; o token não carrega CPF completo se identificador técnico for suficiente.

### D6. Notificações serverless — CONFIRMADA

Notificações serão implementadas com arquitetura serverless no repositório `garage-flow-auth-lambda` (que passa a ser o repositório das functions serverless do projeto): a aplicação publica eventos de mudança de status (transição do outbox atual para fila/barramento de eventos), uma function consome os eventos e envia email via serviço gerenciado (ex.: Amazon SES). O outbox permanece como mecanismo de confiabilidade na origem durante a transição.

### D7. Observabilidade

A fatia Datadog segue detalhada em `specs/003-observabilidade-datadog/`. Ela é requisito P1 da fase completa, mas não deve ser duplicada nesta spec. A integração final precisa aparecer nos dashboards e no vídeo.

## Sequência recomendada

### Fase 0 — Governança e proteção contra perda

1. Confirmar convenção de branches, nomes dos repos, estratégia de homolog/prod e decisão sobre notificações serverless.
2. Registrar baseline do repositório atual, commit, estado remoto, recursos AWS e custos esperados.
3. Verificar se existe backup aproveitável do Terraform state antigo e inventariar documentalmente os endereços/recursos planejados antes de qualquer divisão; se não houver backup/state, registrar formalmente a decisão greenfield.
4. Verificar ausência de segredos nos arquivos que serão copiados para novos repos.

### Fase 1 — Desenho e contratos

1. Criar diagrama-alvo de componentes e sequência de autenticação/abertura de OS.
2. Criar RFCs de autenticação CPF, separação de repositórios, estratégia de ambientes e observabilidade/custos.
3. Definir contratos entre repos: outputs Terraform, secrets, claims JWT, endpoints e tags.
4. Definir estratégia de migração de Terraform state com critério de rollback.

### Fase 2 — Repositórios e pipelines-base

1. Criar os três novos repositórios somente após aprovação.
2. Proteger `main` e `develop` em todos, exigir PR/checks e bloquear push direto/force push.
3. Adicionar/confirmar `soat-architecture` em todos os repositórios.
4. Criar pipelines mínimas de build/test/plan sem deploy destrutivo.
5. Configurar environments/secrets/variables de homologação e produção.

### Fase 3 — Reprovisionamento Terraform separado sem destruição indevida

1. Extrair infra de banco para `garage-flow-infra-database`.
2. Provisionar somente os endereços de banco em state novo/greenfield, **sem duplicar recursos** — cada recurso passa a existir em exatamente um state.
3. Validar `terraform plan` subsequente sem destroy/recreate inesperado.
4. Extrair infra Kubernetes/gateway para `garage-flow-infra-kubernetes` e repetir provisionamento/validação greenfield.
5. Remover ou desativar a configuração Terraform monolítica do monorepo somente depois de states novos validados, plans seguros e aprovação; ela não deve ser tratada como controladora de recursos ativos legados.
6. Configurar deploy automático de homologação e produção das infraestruturas.

### Fase 4 — Lambda de autenticação CPF

1. Implementar validação de CPF e testes.
2. Implementar acesso mínimo ao banco/secret e consulta de cliente ativo.
3. Implementar emissão JWT e testes de expiração/assinatura/claims.
4. Provisionar function por pipeline no repo próprio.
5. Integrar endpoint público no API Gateway.
6. Adaptar authorizer/validação para customer JWT.
7. Validar cenários positivos/negativos em homologação.

### Fase 5 — Aplicação

1. Adaptar security da aplicação para tokens de cliente, se a defesa em profundidade exigir validação local além do gateway.
2. Aplicar autorização por dono nas rotas sensíveis de cliente.
3. Revisar endpoints de tracking/aprovação e compatibilidade com tokens existentes durante migração.
4. Manter migrations Flyway na aplicação e validar abertura de OS end-to-end.
5. Implementar fundação local e US1 da spec 003.
6. Atualizar Dockerfile, README, OpenAPI/Postman e manifests Kubernetes.

### Fase 6 — Observabilidade autorizada

1. Executar tarefas restantes da spec 003.
2. Instalar/configurar Datadog Agent somente após autorização.
3. Validar métricas, logs, traces, dashboards e alertas.
4. Registrar custos/cardinalidade e procedimento de desativação segura.

### Fase 7 — Documentação e entrega

1. Criar diagramas de componentes e sequência finais.
2. Criar RFCs e ADRs formais.
3. Criar justificativa do banco, modelo relacional e diagrama ER.
4. Atualizar README dos quatro repositórios com tecnologias, execução, deploy, diagrama e links.
5. Gravar vídeo de até 15 minutos.
6. Criar PDF final com links, evidências e confirmação de `soat-architecture`.

## Riscos principais

| Risco | Mitigação |
| --- | --- |
| Recriar/destruir RDS/EKS ao reprovisionar ou dividir Terraform | inventário documental, backends separados, plan obrigatório sem destroy, checkpoints antes de apply/destroy e ausência de presumir state legado |
| Exposição de CPF completo | não colocar CPF em JWT/logs/metrics; avaliar hash/criptografia/pesquisa segura |
| Quebra da autenticação admin atual | manter compatibilidade durante transição e testes de regressão |
| Custo de homolog/prod separados | começar com isolamento lógico compartilhado ou aprovar custo adicional explicitamente |
| Deploy de homologação inexistente | criar environments/pipelines antes de validar requisito |
| Ordem circular de infra | contratos/outputs documentados e pipelines sequenciadas |
| Vídeo não demonstrar todos os itens | roteiro orientado pelos requisitos antes da gravação |
| Conta Datadog sair do trial | guardrails em `docs/operations/datadog-account.md` e reavaliação antes de coleta contínua |

## Critérios de pronto por incremento

- **Repos prontos**: quatro repos existem, proteções/checks/collaborator configurados, pipelines verdes.
- **Infra pronta**: plans separados sem destruição indevida; deploys automáticos em homolog/prod.
- **Autenticação pronta**: CPF válido/ativo emite JWT; cenários negativos falham; rotas protegidas validadas.
- **Aplicação pronta**: abertura de OS end-to-end funciona com autenticação esperada e testes passam.
- **Observabilidade pronta**: dashboards, logs, traces e alertas demonstráveis conforme spec 003.
- **Entrega pronta**: docs, READMEs, vídeo e PDF final completos.
