# Checklist de qualidade da especificação: Observabilidade Datadog da fase 3

**Propósito**: validar completude e qualidade da especificação antes do planejamento
**Criada**: 2026-12-03
**Feature**: [spec.md](../spec.md)

## Qualidade de conteúdo

- [x] Sem detalhes de implementação desnecessários (linguagens, frameworks, APIs internas)
- [x] Focada em valor de operação, avaliação e necessidade de negócio
- [x] Escrita de forma compreensível para stakeholders não especialistas
- [x] Todas as seções obrigatórias preenchidas

## Completude de requisitos

- [x] Não há marcadores [NEEDS CLARIFICATION]
- [x] Requisitos são testáveis e não ambíguos
- [x] Critérios de sucesso são mensuráveis
- [x] Critérios de sucesso são independentes de detalhes internos de implementação
- [x] Todos os cenários de aceitação estão definidos
- [x] Casos de borda identificados
- [x] Escopo claramente delimitado
- [x] Dependências e premissas identificadas

## Prontidão da feature

- [x] Todos os requisitos funcionais têm aceitação verificável
- [x] Cenários de usuário cobrem os fluxos principais
- [x] A feature atende resultados mensuráveis definidos nos critérios de sucesso
- [x] Não há vazamento indevido de implementação para a especificação

## Notas

- Datadog, Kubernetes/EKS, RDS, API Gateway e Lambda aparecem porque são restrições explícitas do pedido do usuário e do ambiente já existente, não como decisão acidental de implementação.
- O enunciado oficial completo da fase 3 foi revisado; a especificação delimita explicitamente a fatia de observabilidade para evitar presunção de escopo.

## Validação final T051 — 2026-12-04

Validação executada contra `spec.md`, evidências versionadas, artefatos locais e leitura remota somente leitura do Datadog. Nenhuma mutação AWS/Kubernetes/Datadog foi feita nesta validação.

### Histórias de usuário

- [x] **US1 — telemetria segura**: correlação preservada/gerada, logs JSON, métricas de OS, traces correlacionados e ausência de dados sensíveis foram evidenciados em T019/T029/T049; indisponibilidade do coletor não bloqueou negócio e foi detectável em T040.
- [x] **US2 — visibilidade Kubernetes/AWS**: CPU, memória, réplicas/HPA, readiness, logs, métricas e traces do workload foram observados no kind. A lacuna de EKS/RDS/API Gateway/Lambda reais está explicitamente documentada porque a infraestrutura AWS foi removida; essa ausência não é representada como validação AWS.
- [x] **US3 — dashboards**: os dois painéis existem remotamente, usam template variables `env/service/version` e foram reconciliados. O painel de OS não retém filtro de status em maiúsculas e usa `in_diagnosis,in_execution,finished`; percentis foram observados após tráfego/transições novos.
- [x] **US4 — alertas e recuperação**: nove monitores existem com `project:garage-flow` e canal externo não versionado. T039 detectou falha SMTP fictícia em 2min44s, o responsável confirmou o e-mail, o fluxo local recuperou em 47s e os monitores esparsos voltaram a `OK` após `default_zero`; T040 evidenciou ausência/retorno de telemetria.
- [x] **US5 — operação reproduzível**: README, documentação de handoff da fase 3, posteriormente consolidada em `docs/operations/phase-3-post-main-handoff.md`, infra README, runbooks, custos/cardinalidade, tracing, instalação/remoção e evidências foram atualizados. T049 reproduziu a validação local Docker em sessão posterior com adaptação documentada de portas.

### Critérios de sucesso mensuráveis

- [x] **SC-001**: 51/51 logs analisados na validação T029 tinham `correlationId` válido e não vazio.
- [x] **SC-002**: logs, métricas e traces foram localizados pelos identificadores controlados `obs-validation-*`; as consultas e resultados estão registrados em `docs/operations/observability-validation.md`.
- [x] **SC-003**: tráfego/transições novos apareceram em métricas/percentis e queries de dashboard dentro da janela de cinco minutos; evidência de 16:00–16:03Z.
- [x] **SC-004**: a falha controlada atingiu alerta em 2min44s, abaixo do limite de cinco minutos.
- [x] **SC-005**: amostra de 51 logs e 31 spans indexados totalizou 82 eventos sem senhas, tokens, segredos, documentos completos ou payloads pessoais controlados; T049 também não encontrou termos sensíveis em logs/métricas locais.
- [x] **SC-006**: regressões automatizadas e validação manual mantiveram o comportamento de negócio; T040 mostrou a aplicação operando sem o Agent e T049 completou fluxo local.
- [x] **SC-007**: a medição documentada não mostrou regressão prática no fluxo crítico local (p95 de 15 ms) e o overhead unitário do adapter ficou na ordem de centenas de nanossegundos; medida em EKS real permanece limitação explícita, não evidência inventada.
- [x] **SC-008**: T049 executou o quickstart local em sessão posterior a partir da documentação, usando portas alternativas porque os containers legados ocupavam as portas padrão; a adaptação e a limpeza foram registradas.

### Ressalvas finais aceitas/documentadas

- A validação Kubernetes/Datadog foi em kind local, não em EKS. RDS, API Gateway, Lambda authorizer, Secrets Store CSI real e integração AWS-Datadog seguem pendentes até haver infraestrutura autorizada.
- Não foi executado um teste dedicado de reinicialização de pod apenas para o cenário de restart; o monitor e a query foram validados, mas essa falha específica não deve ser apresentada como exercitada.
- O monitor de memória estava em `Warn` na reconsulta final de 19:37Z por uso do workload local. Isso é sinal operacional real do ambiente kind e não invalida T039/T040.
- A tag remota/versionada `notification-channel:pending-t038` é cosmética e histórica; o canal funcional foi configurado fora do repositório. Alterá-la exigiria reconciliação remota separada e autorizada.
