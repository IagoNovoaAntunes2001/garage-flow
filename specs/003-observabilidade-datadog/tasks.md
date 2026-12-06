# Tarefas: Observabilidade Datadog da fase 3

**Entrada**: artefatos de design em `/specs/003-observabilidade-datadog/`
**Pré-requisitos**: plan.md, spec.md, research.md, data-model.md, contracts/, quickstart.md
**Organização**: tarefas agrupadas por história para permitir implementação e validação incremental.

## Fase 1: Setup e decisões externas

**Propósito**: remover ambiguidades operacionais sem executar ações externas não autorizadas.

- [x] T001 Registrar a decisão sobre enunciado oficial da fase 3 e escopo de observabilidade em `specs/003-observabilidade-datadog/research.md`
- [x] T002 Criar `docs/operations/datadog-account.md` documentando conta/organização escolhida, site/região, responsáveis, ambiente e procedimento de emissão/rotação de chaves sem armazenar segredos
- [x] T003 Criar `observability/datadog/README.md` com convenções de tags, nomes lógicos de métricas, ambientes e regra de nunca versionar chaves Datadog

## Fase 2: Fundação bloqueante

**Propósito**: preparar logging, endpoint operacional e configuração segura antes das histórias.

- [x] T004 Adicionar dependência estável de Micrometer Prometheus em `build.gradle` e registrar motivo/versão no controle de dependências existente
- [x] T005 [P] Criar testes de exposição/segurança do Actuator em `src/test/kotlin/com/example/techchallenge/shared/infrastructure/observability/ObservabilityActuatorIntegrationTest.kt`
- [x] T006 Configurar logs JSON estruturados e exposição mínima `health,prometheus` em canal interno de management em `src/main/resources/application.properties` e `src/main/resources/application-local.properties`, corrigindo `src/main/kotlin/com/example/techchallenge/shared/infrastructure/observability/CorrelationIdFilter.kt` para que o log HTTP seja emitido antes da remoção do `correlationId` do MDC
- [x] T007 Ajustar `docker-compose.yml` e documentação local para expor o canal de management somente para validação local, sem alterar rotas públicas de negócio
- [x] T008 Executar `./gradlew test` para confirmar que a fundação não quebra autenticação, health checks e fluxos existentes antes de seguir para US1

**Checkpoint**: logs estruturados e métricas operacionais podem ser validados localmente sem credenciais Datadog.

## Fase 3: US1 — Telemetria segura da aplicação (P1)

**Objetivo**: logs correlacionados, métricas customizadas e base de traces sem dados sensíveis nem bloqueio do negócio.

**Teste independente**: executar fluxos locais de OS com telemetria habilitada/desabilitada; verificar JSON, correlação, endpoint Prometheus e continuidade das operações.

### Testes primeiro

- [x] T009 [P] [US1] Criar testes unitários do contrato de telemetria de OS em `src/test/kotlin/com/example/techchallenge/serviceorder/application/ServiceOrderTelemetryTest.kt`
- [x] T010 [P] [US1] Criar testes de cardinalidade/privacidade de métricas em `src/test/kotlin/com/example/techchallenge/serviceorder/infrastructure/observability/MicrometerServiceOrderTelemetryTest.kt`
- [x] T011 [P] [US1] Ampliar testes de correlação/log estruturado em `src/test/kotlin/com/example/techchallenge/shared/infrastructure/observability/ObservabilityLoggingIntegrationTest.kt`

### Implementação

- [x] T012 [US1] Definir porta de telemetria de negócio em `src/main/kotlin/com/example/techchallenge/serviceorder/application/port/ServiceOrderTelemetry.kt` com operações para criação, transição, duração, decisão e falha
- [x] T013 [US1] Implementar adapter Micrometer de baixa cardinalidade em `src/main/kotlin/com/example/techchallenge/serviceorder/infrastructure/observability/MicrometerServiceOrderTelemetry.kt`
- [x] T014 [US1] Instrumentar criação bem-sucedida de OS após persistência em `src/main/kotlin/com/example/techchallenge/serviceorder/application/usecase/CreateServiceOrder.kt`
- [x] T015 [US1] Instrumentar transições e duração por status após persistência nos use cases de ciclo de OS em `src/main/kotlin/com/example/techchallenge/serviceorder/application/usecase/`
- [x] T016 [US1] Instrumentar resultados classificados de decisões externas em `src/main/kotlin/com/example/techchallenge/serviceorder/application/usecase/DecideExternalQuotation.kt` sem registrar tokens/reason sensível
- [x] T017 [US1] Instrumentar envios e falhas de notificação em `src/main/kotlin/com/example/techchallenge/serviceorder/infrastructure/notification/StatusNotificationWorker.kt` usando categorias controladas
- [x] T018 [US1] Garantir que falha/indisponibilidade do registro de telemetria não altere resultado transacional dos use cases, com teste de regressão em `src/test/kotlin/com/example/techchallenge/serviceorder/`
- [x] T019 [US1] Validar localmente `quickstart.md` itens 1–5 e registrar resultado em `docs/operations/observability-validation.md`

**Checkpoint US1 local**: a aplicação emite métricas/logs operacionais úteis sem depender de uma conta Datadog. A confirmação ponta a ponta de traces/correlação distribuída depende da instrumentação e validação em T025/T029.

## Fase 4: US2 — Visibilidade Kubernetes e AWS (P1)

**Objetivo**: coletar sinais de workload, cluster e serviços AWS gerenciados sem publicar endpoints operacionais.

**Teste independente**: em cluster autorizado, confirmar CPU/memória/réplicas/restarts da aplicação e sinais disponíveis de RDS/API Gateway/Lambda, ou documentar pendência autorizada.

- [x] T020 [P] [US2] Criar validação automatizada de manifests em `scripts/validate-k8s-observability.sh` para labels unificadas, ausência de `latest`, porta de management e anotações OpenMetrics
- [x] T021 [US2] Atualizar `k8s/deployment.yaml` com unified service tags, porta de management, probes adequadas e anotações de coleta/instrumentação controladas
- [x] T022 [US2] Atualizar `k8s/service.yaml` para expor o canal de management apenas conforme necessidade interna de scraping/health check
- [x] T023 [US2] Criar configuração revisada do Datadog Agent sem segredos em `k8s/datadog/values.yaml`, incluindo logs, APM, eventos e coleta Kubernetes mínima
- [x] T024 [US2] Criar exemplo de configuração de segredo externo em `k8s/datadog/secret.example.yaml` e instruções em `docs/operations/datadog-agent-install.md`
- [x] T025 [US2] Definir versão Java tracer fixada/revisada e configuração de injeção por Admission Controller em `k8s/deployment.yaml` ou `k8s/datadog/values.yaml`, incluindo `DD_LOGS_INJECTION` e tagueamento restrito somente de `x-correlation-id` como `correlation_id`
- [x] T026 [US2] Documentar permissões cluster-wide, comando de instalação, comando de remoção e autorização obrigatória em `docs/operations/datadog-agent-install.md`
- [x] T027 [P] [US2] Criar desenho/opção Terraform da integração AWS-Datadog para RDS/API Gateway/Lambda em `infra/datadog-integration.tf` ou documentar explicitamente por que fica manual/fora do MVP em `infra/README.md`
- [x] T028 [US2] Atualizar health check/target group/probes em `infra/gateway.tf` somente se a separação da porta de management exigir, mantendo rota pública sem `/actuator/prometheus`
- [x] T029 [US2] Executar validação autorizada em homologação/demonstração conforme `quickstart.md` item 3 e registrar métricas de plataforma, logs, traces e correlação observados em `docs/operations/observability-validation.md`

**Checkpoint US2**: Kubernetes e integrações essenciais são visíveis ou possuem lacuna formalmente registrada.

## Fase 5: US3 — Dashboards operacionais e de negócio (P2)

**Objetivo**: transformar telemetria em painéis compreensíveis para operação e demonstração.

**Teste independente**: gerar tráfego/ciclo de OS controlado e confirmar atualização dos widgets em até cinco minutos no ambiente correto.

- [x] T030 [P] [US3] Criar definição versionada do dashboard operacional em `observability/datadog/dashboard-operacao.json` conforme `contracts/dashboards.md`
- [x] T031 [P] [US3] Criar definição versionada do dashboard de OS em `observability/datadog/dashboard-ordens-servico.json` conforme `contracts/dashboards.md`
- [x] T032 [US3] Criar procedimento de aplicação/exportação dos dashboards em `docs/operations/datadog-dashboards.md` sem depender exclusivamente de edição manual não rastreada
- [x] T033 [US3] Aplicar os dashboards somente na conta/ambiente autorizado e validar consultas por MCP/API em `docs/operations/observability-validation.md`
- [x] T034 [US3] Capturar evidências não sensíveis ou registrar impossibilidade de captura em `docs/submission/observabilidade-fase-3.md`

**Checkpoint US3**: os dois painéis mínimos podem ser abertos e explicados durante a demonstração.

## Fase 6: US4 — Alertas e recuperação (P2)

**Objetivo**: detectar falhas importantes, orientar primeira resposta e demonstrar recuperação.

**Teste independente**: provocar falha controlada em ambiente autorizado, observar alerta, corrigir causa e documentar retorno ao normal.

- [x] T035 [P] [US4] Criar definições versionadas dos monitores obrigatórios em `observability/datadog/monitors.json` conforme `contracts/alerts.md`
- [x] T036 [P] [US4] Criar runbook inicial de falhas de processamento/integração em `docs/operations/runbook-os-processing-failures.md`
- [x] T037 [P] [US4] Criar runbook de indisponibilidade/latência/saturação em `docs/operations/runbook-application-health.md`
- [x] T038 [US4] Aplicar monitores na conta/ambiente autorizado e configurar canal de notificação sem escrever endereços/tokens sensíveis no repositório
- [x] T039 [US4] Executar falha controlada de notificação/integração, registrar disparo, causa, tempo de detecção e recuperação em `docs/operations/observability-validation.md`
- [x] T040 [US4] Executar teste de ausência/retorno de telemetria ou documentar limitação de amostragem/coleta em `docs/operations/observability-validation.md`

**Checkpoint US4**: alertas essenciais têm dono, ação inicial e evidência de funcionamento.

## Fase 7: US5 — Evidências e operação reproduzível (P3)

**Objetivo**: deixar a configuração auditável, repetível e pronta para apresentação acadêmica.

**Teste independente**: uma pessoa sem contexto prévio consegue entender o que foi instalado, validar localmente, identificar pendências e não executar ações externas sem autorização.

- [x] T041 [P] [US5] Medir e documentar impacto de performance da instrumentação nos fluxos críticos em `docs/operations/observability-performance.md`
- [x] T042 [P] [US5] Revisar custo/cardinalidade das métricas coletadas e registrar lista aprovada em `docs/operations/datadog-cost-cardinality-review.md`
- [x] T043 [P] [US5] Documentar sampling de traces, correlação logs/traces e limitações conhecidas em `docs/operations/datadog-tracing.md`
- [x] T044 [US5] Consolidar evidências da implementação, dashboards, alertas e validações em `docs/submission/observabilidade-fase-3.md`
- [x] T045 [US5] Atualizar `README.md`, documentação de handoff da fase 3, posteriormente consolidada em `docs/operations/phase-3-post-main-handoff.md`, e `infra/README.md` com instruções finais, permissões, custos e procedimento de desativação segura
- [x] T046 [US5] Atualizar `specs/003-observabilidade-datadog/spec.md` e `specs/003-observabilidade-datadog/research.md` se decisões reais divergirem do planejado

## Fase 8: Polimento e validação cruzada

**Propósito**: regressão completa, segurança e preparação de PR.

- [x] T047 [P] Executar `./gradlew clean test` e corrigir falhas relacionadas à observabilidade
- [x] T048 [P] Executar `./gradlew build koverVerify` e confirmar cobertura mínima exigida pela constituição
- [x] T049 [P] Executar validação local Docker conforme `specs/003-observabilidade-datadog/quickstart.md`
- [x] T050 [P] Revisar diff e logs de teste procurando segredos, tokens, documentos completos e endpoints públicos de Actuator
- [x] T051 Executar validação final de todos os critérios de aceite em `specs/003-observabilidade-datadog/spec.md` e atualizar `specs/003-observabilidade-datadog/checklists/requirements.md`

## Dependências e ordem

1. Setup não bloqueia código local, mas bloqueia qualquer aplicação real em Datadog/AWS.
2. Fase 2 bloqueia US1 e influencia US2.
3. US1 pode ser concluída localmente sem conta Datadog.
4. US2 depende de autorização externa e das decisões de conta/permissões.
5. US3 e US4 dependem de US1 e US2 para dados significativos.
6. US5 depende das evidências das histórias anteriores.
7. Polimento é a última fase antes de PR.

## Estratégia de implementação

### MVP primeiro

1. Concluir fundação.
2. Concluir US1 localmente.
3. Validar métricas/logs/correlação e só então preparar cluster/Datadog.
4. Se a conta ou autorização atrasar, entregar US1 + configuração revisada + pendências explícitas, sem burlar segurança.

### Oportunidades de paralelismo

- T005, T009, T010 e T011 podem ser escritos em paralelo por arquivos independentes.
- T030 e T031 podem ser preparados em paralelo.
- T035, T036 e T037 podem ser preparados em paralelo.
- T041, T042 e T043 podem ser documentados em paralelo depois da validação.
- Validação Kubernetes/AWS não deve ocorrer em paralelo com mudanças não revisadas em produção/demonstração.

## Critérios de aceite por história

- **US1**: fluxo local de OS continua íntegro; logs JSON possuem correlação; métricas customizadas aparecem; dados sensíveis e alta cardinalidade ausentes.
- **US2**: workload/cluster/AWS essenciais visíveis ou lacuna documentada; métricas não ficam publicamente acessíveis.
- **US3**: painéis operacional e de OS atualizam com tráfego controlado no ambiente correto.
- **US4**: alerta dispara em falha controlada, contém contexto suficiente e recupera após correção.
- **US5**: documentação permite repetir validação, entender custos/limitações e desativar com segurança.
