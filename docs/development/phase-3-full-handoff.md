# Handoff — fase 3 completa do Garage Flow

**Data**: 2026-12-04 (sessão 7 — T038 concluída; dados p50/p95 ainda pendentes)
**Workspace correto**: `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow`
**Branch atual**: `feature/fase3-observabilidade-datadog`
**Origem**: clone de `https://github.com/IagoNovoaAntunes2001/garage-flow.git`

> ## GUARDRAIL DE CONTEXTO (instrução permanente do responsável)
> Se a sessão consumir contexto demais, PARE o trabalho em estado estável, atualize este
> handoff com o estado exato e prossiga em nova sessão. Nunca continue operando com
> contexto degradado. O responsável deve ser avisado antes da troca de sessão.

## Estado atual — LEIA PRIMEIRO (atualizado 2026-12-03, sessão 7)

**Fase**: spec 003 T001–T028 e T030–T032/T035–T037/T041–T043 concluídas e validadas em artefatos locais/versionados. Os achados estáticos 1–4 da sessão 6 foram corrigidos e publicados no commit `9822e5d` (`fix: corrigir lacunas estáticas de observabilidade`); o achado 5 virou pré-requisito documentado de T029. T029, T033, T034 e T038–T040 permanecem pendentes porque exigem conta Datadog, cluster, canal externo, aplicação real ou falha controlada. O responsável autorizou as pendências externas nesta sessão, exceto tocar em recursos DossiVerde; entretanto a execução de T029 está temporariamente bloqueada pela reautenticação AWS interativa do profile `garage-flow` e pela disponibilização/verificação segura das credenciais Datadog.
**O trabalho foi commitado e a branch foi publicada no remoto.** Antes de qualquer nova alteração, confirmar `git status --short --branch` e `git log --oneline -3`. Não apagar, não resetar e não usar `git clean` em trabalho alheio.

### Sessão 7e — canal de alerta configurado (2026-12-04)

- O responsável escolheu seu e-mail como canal e forneceu o endereço no chat. Ele foi configurado diretamente nos 9 monitores `Garage Flow —`; **não foi versionado**. Todos os PUTs retornaram 200 e T038 foi marcada. Commit `3cc1219`.
- Atenção: o monitor de memória já estava em `Alert`; pode chegar e-mail real desse alerta local. Isso não é T039.
- `p50/p95` ainda sem séries em `15:47Z`, apesar de `includePercentiles=true`. Reconsultar mais tarde; se persistir, investigar limitação de buckets OpenMetrics/DDSketch.
- Próximas pendências: T039 falha controlada, revalidação percentis, T044/T045/T046/T049/T051. Cluster kind segue rodando.

### Sessão 7d — application key, percentis, dashboards e monitores (2026-12-04)

- O responsável salvou uma Datadog application key em `~/.garage-flow-datadog.env` fora do repositório. O valor nunca foi impresso/commitado. Ela tem 40 caracteres e funcionou em probe read/write. Não copiar esse arquivo nem pedir para colar o valor no chat.
- Percentile aggregations ativadas via API somente nas duas distribuições `garage_flow.http_server_requests_seconds` e `garage_flow.service_order_status_duration_seconds`, com tags controladas. `missing_aggregation` desapareceu, mas até `15:43Z` `p50/p95` ainda retornavam 0 séries enquanto `avg/max/count` tinham dados; reconsultar antes de declarar widgets percentis preenchidos.
- Dashboards aplicados: `Garage Flow — Operação` ID `4i5-cy6-etf`; `Garage Flow — Ordens de serviço` ID `ixm-ed8-7th`. Para a API atual foi necessário remover `is_read_only`, `live_span` e tags arbitrárias do metadata; definições versionadas foram corrigidas. T033 e T034 marcadas; evidência em `docs/submission/observabilidade-fase-3.md`.
- Nove monitores passaram em `POST /api/v1/monitor/validate` e foram criados. IDs/estado inicial estão em `docs/operations/observability-validation.md`. Memória estava `Alert`, ausência de telemetria/CPU/5xx/restarts `OK`, demais `No Data`. **Nenhum destinatário/canal foi configurado**; T038 continua pendente por causa disso. Não usar canal DossiVerde.
- Commit publicado: `3e43126` (`feat: aplicar dashboards e monitores no Datadog`).
- Pendências imediatas: escolher canal de notificação Garage Flow e concluir T038; reconsultar p50/p95; executar/documentar T039 se canal e monitores estiverem prontos; T044/T045/T046/T049/T051 continuam abertas. Cluster kind continua rodando por escolha do responsável.

### Sessão 7c — T040, regressões e bloqueio de escrita Datadog (2026-12-04)

- O responsável optou por **manter o cluster kind rodando** e depois orientou “vc segue”. Não remover o cluster sem nova confirmação. Nada em AWS/DossiVerde foi alterado.
- A sessão AWS local expirou; o responsável autorizou `aws login`. O login foi concluído no projeto `192813646576` e usado somente para inspeção read-only. Secrets Manager contém somente `dossiverde-prod/datadog/api-key`: string simples de 32 caracteres hexadecimais. **Não há application key Datadog no inventário**. Sem application key ou MCP com escrita, não é possível ativar percentis nem aplicar dashboards/monitores; não tentar usar a API key como app key.
- T040 executada e marcada: o DaemonSet `datadog-agent` foi afastado por `nodeSelector` impossível em `2026-12-04T04:39:21Z`; a estação suspendeu durante a noite e a janela ficou maior que os 10 minutos planejados. Havia 0 pods do node Agent. Restore em `15:09:44Z`, DaemonSet pronto `15:10:14Z`, primeiro ponto pós-restore `15:10:16Z`. CPU tinha 14 pontos antes, 0 pontos na janela de ausência e 4 pontos depois; 5/5 logs `obs-telemetry-return-*` chegaram. Evidência completa em `docs/operations/observability-validation.md`.
- Uso reconsultado: hora 23:00 UTC de 2026-12-03 teve `ingested_spans=4.121.002 bytes`, contra baseline próximo de 1,72–1,74 MiB/hora; incremento bruto aproximado de 2,39 MiB na hora de validação. Tratar como ordem de grandeza em organização compartilhada, não atribuição exata.
- Regressões executadas: `./gradlew clean test` ✅ 131 testes, 0 falhas, 0 erros, 2 skipped, 46 arquivos; `./gradlew build koverVerify` ✅; scan de diff/logs sem segredos. T047, T048 e T050 marcadas.
- Commit publicado: `0aec249` (`test: validar ausência e retorno de telemetria`).
- T044/T045/T046/T049/T051 ainda não estão concluídas. T033/T034/T038/T039 permanecem bloqueadas especificamente por credencial de escrita Datadog/application key e, para T039, pela dependência de monitores/canal. Não inventar nem pedir para colar segredo no chat; usar gerenciador de credenciais se o responsável escolher fornecer uma app key.

### Sessão 7b — T029 executada em Kubernetes local descartável (2026-12-03)

- O responsável explicou que o projeto AWS `361659539017` foi removido por custo e autorizou usar o que existe hoje, pensando em custo. Inventário somente leitura do projeto AWS atualmente acessível `192813646576` em `us-east-2`: **sem** EKS/ECS/ECR/RDS/EC2. Nada foi criado em AWS e nenhum recurso DossiVerde foi alterado.
- Por custo, T029 foi executada em cluster local descartável `kind-garage-flow-obs` (kind v0.30.0/Kubernetes v1.34.0). Isso validou Kubernetes/Datadog, mas **não** substitui EKS nem valida AWS gerenciado. O cluster local ainda existia ao final da sessão; remover somente com confirmação do responsável.
- Commit publicado: `5b5947a` (`feat: validar observabilidade em kubernetes controlado`). Checkbox T029 marcado em `specs/003-observabilidade-datadog/tasks.md` após evidência registrada em `docs/operations/observability-validation.md`.
- Evidências principais: Agent `3/3 Running`, Cluster Agent `1/1 Running`, Operator 0 pods, Remote Configuration false, webhook `failurePolicy=Ignore`; rollout de 2 réplicas com init containers Datadog; `/actuator/prometheus` 404 na porta pública e 200 na management; 45 requisições `obs-validation-c-001..045`; 51 logs Datadog correlacionados e 31 spans indexados com `correlation_id`, todos com `service/env/version` corretos e 0 termos sensíveis controlados; métricas customizadas, CPU/memória e HPA observadas.
- Correções novas publicadas: chart `3.279.0` habilita Operator e Remote Configuration por padrão, então `datadog.operator.enabled=false` e `remoteConfiguration.enabled=false` de nível superior foram adicionados; `labelsAsTags` foi necessário para que métricas `kubernetes_state.hpa.*` carreguem `env/service/version` de Deployment/HPA. Validação estática agora tem **68 verificações**; `helm template` confirmou 0 ocorrências de `datadog-agent-operator`.
- Limitações/adaptações locais: CSI substituído por Secret comum no mesmo mount path; PostgreSQL efêmero dentro do kind; `datadog.kubelet.tlsVerify=false` usado somente no kind; sem metrics-server no kind, portanto `hpa.desired_replicas=0` mesmo com current=2/min=2/max=4. No EKS alvo o metrics-server é add-on.
- Achado 5 confirmado: `garage_flow.http_server_requests_seconds` e `garage_flow.service_order_status_duration_seconds` não possuem tag configuration/percentile aggregations; `p50`/`p95` retornam `missing_aggregation`. A ativação não foi feita porque não há application key disponível e o MCP Datadog é somente leitura. É pré-requisito para T033/T038.
- `percentile(last_15m):p95:` continua sendo sintaxe de evaluation aggregation de monitor a validar em T038; não é aceita como query geral de Metrics Explorer. Queries exploratórias usam `p95:` após ativação.
- Uso/custo: baseline antes da validação `ingested_spans=1.730.379 bytes` na hora 17:00 UTC. Usage API ainda estava atrasada e só mostrava até 18:00 UTC ao final; delta precisa ser reconsultado depois. O uso foi local, sem custo AWS de compute.
- Credenciais: a API key Datadog existente no cofre foi usada sem exposição; nenhuma application key foi encontrada. O profile `garage-flow` local aponta para projeto removido e segue expirado/inutilizável; o profile default local e o AWS MCP estavam na conta `192813646576`. Não usar esse acesso para criar recursos sem nova confirmação.
- Próximos passos seguros: confirmar/remover cluster kind; obter application key/canal de escrita Datadog ou pedir ativação manual dos percentis; então T033 dashboards, T034 evidências, T038/T039 monitores/canal e T040 falha controlada. Se EKS for recriado, complementar T029 em ambiente real antes de considerar a lacuna AWS fechada.

### Sessão 7 — correções locais publicadas e preparação da validação externa (2026-12-03)

- Estado inicial confirmado: branch `feature/fase3-observabilidade-datadog`, HEAD `ecd7192`; o working tree continha apenas a atualização de handoff da sessão 6, preservada e commitada.
- O responsável autorizou explicitamente as pendências externas, exceto tocar no DossiVerde. Mesmo assim, nenhuma instalação/alteração AWS, Kubernetes ou Datadog foi executada porque a autenticação local expirou antes da primeira ação.
- Correções locais publicadas em `9822e5d`: unified tags completas no metadata do Deployment e do HPA; pipeline/manual renderizam a versão também no HPA; dashboard operacional passa a cobrir CPU/memória versus request/limit e réplicas current/desired/min/max do HPA; monitor de latência usa `percentile(last_15m):p95:...`; falha de entrega passa a emitir campo JSON estruturado `error_type=delivery_failed`; quickstart/documentação registram o pré-requisito de percentile aggregations no Metrics Catalog.
- Validações executadas antes do commit: `scripts/validate-k8s-observability.sh` ✅ **65 verificações**; parse JSON/YAML ✅; validação estrutural dashboards/monitores ✅; compile Kotlin/test Kotlin ✅; classe `ServiceOrderLifecycleIntegrationTest` ✅; `./gradlew clean test` ✅ **131 testes, 0 falhas, 0 erros, 2 skipped**; `./gradlew build koverVerify` ✅; `git diff --check` ✅; scan das linhas adicionadas sem segredos/hex suspeitos ✅.
- Push executado com sucesso para `origin/feature/fase3-observabilidade-datadog`: `ecd7192..9822e5d`.
- Checagem externa somente leitura: `kubectl` aponta para o contexto `arn:aws:eks:us-east-2:361659539017:cluster/garage-flow`; entretanto `aws sts get-caller-identity --profile garage-flow` falhou com sessão expirada. O AWS MCP atual responde pela conta `192813646576`, não pela conta esperada `361659539017`, portanto não deve ser usado para mutações do Garage Flow até correção/reconexão. `DD_API_KEY`/`DD_APP_KEY` não estavam presentes no ambiente nem no `.env` local.
- Próximo passo seguro: executar `aws login --profile garage-flow` somente após confirmação interativa do responsável, escolhendo/confirmando a conta `361659539017`; depois validar acesso somente leitura ao cluster e procurar credenciais Datadog em cofre autorizado. Se não existirem, pedir ao responsável que as forneça por canal seguro. Somente então iniciar T029.

### Sessão 6 — revisão estática sem ações externas (2026-12-03)

- Estado inicial confirmado: branch `feature/fase3-observabilidade-datadog`, sincronizada com `origin`, working tree limpo; HEAD remoto/local `ecd7192` (`docs: registrar publicação da branch da fase 3`). **Nenhuma** ação em AWS, Kubernetes, GitHub ou Datadog foi executada; nenhum segredo foi escrito.
- Leituras obrigatórias refeitas: handoff, `docs/operations/observability-validation.md`, `specs/003-observabilidade-datadog/tasks.md`, contratos, plano, pesquisa, modelo, quickstart, spec e constituição.
- Verificações locais executadas nesta revisão: `scripts/validate-k8s-observability.sh` ✅ 56 verificações; parse JSON dos dois dashboards e de `monitors.json` ✅; parse YAML de deployment/service/hpa/values/secret exemplo ✅.
- Achados estáticos que devem ser corrigidos ou confirmados antes de T029/T033/T038:
  1. `k8s/deployment.yaml` tem unified service tags somente no template do pod; a configuração completa recomendada pela Datadog também coloca `tags.datadoghq.com/env|service|version` no metadata do workload pai (Deployment). Avaliar também o HPA, porque métricas `kubernetes_state.hpa.*` só carregam `env/service/version` se essas labels estiverem no objeto consultado.
  2. O dashboard operacional ainda não cobre integralmente o contrato de capacidade: mostra CPU/memória versus request e pods prontos, mas não mostra uso versus limit nem um widget de HPA com réplicas atuais/desejadas/mínimas/máximas.
  3. A query do monitor de latência usa `p95(last_15m):p95:...`; a documentação de monitores/percentis de distribuição indica a forma `percentile(last_15m):p95:...`. Corrigir/validar antes de T038.
  4. O runbook de falhas sugere busca de log por `@error_type:delivery_failed`, mas o log atual do worker não emite esse campo estruturado; a métrica possui a label, o log não. Ajustar o runbook ou a instrumentação de log antes da falha controlada.
  5. Percentis de métricas de distribuição podem exigir ativação das “percentile aggregations” no Metrics Catalog da conta autorizada. T029 deve verificar isso para `garage_flow.http_server_requests_seconds` e `garage_flow.service_order_status_duration_seconds`; se ativação for necessária, é ação externa que exige autorização explícita e deve ser registrada.
- Nenhum código/manifesto/dashboard/monitor foi alterado nesta revisão. Próximo passo seguro recomendado: em nova sessão ou após confirmação do responsável, executar uma fatia corretiva local pequena dos achados 1–4 e documentar o achado 5 como pré-requisito de T029; somente depois pedir autorização para validação externa.

### Spec 003 — sessão 5: T030–T032, T035–T037 e T041–T043 concluídas localmente

- Checkboxes T030, T031, T032, T035, T036, T037, T041, T042 e T043 marcados em `specs/003-observabilidade-datadog/tasks.md` somente após validação local.
- Evidência consolidada acrescentada em `docs/operations/observability-validation.md`, seção “Validação local US3/US4/US5 — dashboards, monitores, runbooks, performance, custo e tracing (2026-12-03)”.
- Pendência técnica da sessão 4 fechada: buckets de histograma foram habilitados deliberadamente em `src/main/resources/application.properties` para `http.server.requests` (`50ms`–`5s`) e `garage.flow.service.order.status.duration` (`30s`–`48h`); `ObservabilityActuatorIntegrationTest` confirma `http_server_requests_seconds_bucket` e `garage_flow_service_order_status_duration_seconds_bucket` no scrape interno.
- Novos artefatos:
  - `observability/datadog/dashboard-operacao.json`;
  - `observability/datadog/dashboard-ordens-servico.json`;
  - `docs/operations/datadog-dashboards.md`;
  - `observability/datadog/monitors.json` — nove definições, sem destinatário externo por canal ainda indecidido;
  - `docs/operations/runbook-os-processing-failures.md`;
  - `docs/operations/runbook-application-health.md`;
  - `docs/operations/observability-performance.md`;
  - `docs/operations/datadog-cost-cardinality-review.md`;
  - `docs/operations/datadog-tracing.md`;
  - `src/test/kotlin/com/example/techchallenge/serviceorder/application/ObservabilityPerformanceMeasurementTest.kt` — medição opt-in, fora do CI normal.
- Validações executadas nesta sessão: parse JSON dos dashboards/monitores ✅; validação estrutural local dos artefatos ✅; `scripts/validate-k8s-observability.sh` ✅ **56 verificações**; teste específico de actuator/histogramas ✅; `./gradlew clean test` ✅ **131 testes, 0 falhas, 0 erros, 2 skipped**; `./gradlew build koverVerify` ✅; `git diff --check` ✅; scan local sem hex longos/segredos/canais ✅.
- Medição opt-in observada: `instrumentedNsPerOp=207`, `noopNsPerOp=29`, overhead estimado **178 ns por chamada de telemetria**; fluxo crítico com 10.000 OS manteve `p95Ms=15`, igual ao baseline local da fase 2 e abaixo do alvo preliminar de 500 ms. Isso não substitui validação em EKS com Agent/tracer.
- **Não houve** aplicação de dashboards/monitores, configuração de canal externo, instalação de agente, `terraform apply`, `kubectl apply` ou ação real em AWS/Kubernetes/Datadog. Ao final da sessão, o responsável autorizou commit/push da branch; o commit principal foi `1bcd7d6`.

### Decisões técnicas da sessão 5 — não reabrir sem motivo

1. Percentis operacionais usam distribuições derivadas dos buckets Prometheus; `collect_counters_with_distributions` permanece desativado. Não adicionar `.sum`/`.count` de histogramas à lista OpenMetrics sem revisão de cardinalidade.
2. Dashboards usam template variables `env`, `service` e `version`; o default operacional é `homologacao`. `version=*` é só para exploração inicial — a validação/demonstração deve escolher a versão implantada.
3. Widgets de RDS/API Gateway/Lambda existem propositalmente para evidenciar a lacuna da integração AWS-Datadog; ausência de dados nesses widgets é esperada até integração manual autorizada.
4. `monitors.json` é um envelope versionado (`schema_version=garage-flow.monitors.v1`) contendo metadados locais e `payload` pronto para `POST /api/v1/monitor`; o payload não inclui IDs nem destinatários. Canal externo só em T038, fora do repositório.
5. Queries complexas de monitores — principalmente taxa 5xx com volume mínimo e `monotonic_diff` de restarts — estão marcadas como `pending_T038_authorized_account` e devem ser validadas na UI/API autorizada antes de confiar nelas.
6. Medição de performance unitária é opt-in por variável `OBSERVABILITY_PERFORMANCE=true`; não transformar timing de máquina em gate instável de CI.

### Spec 003 — concluído localmente (T001–T019)

- Checkboxes T001–T019 marcados em `specs/003-observabilidade-datadog/tasks.md` somente após validação.
- Registro de validação local: `docs/operations/observability-validation.md` ✅
  - `./gradlew clean test`: **BUILD SUCCESSFUL**, 129 testes, 0 falhas, 0 erros, 1 skipped.
  - `./gradlew build koverVerify`: **BUILD SUCCESSFUL**, gate de cobertura 80% sem violação.
  - docker compose local: backend/postgres/mailpit healthy.
  - `X-Correlation-ID: obs-local-001` retornado em resposta `400` de autenticação inválida e presente em log JSON com `service=garage-flow`, `env=local`, `version=dev`.
  - `/actuator/health` e `/actuator/prometheus` responderam `200` na porta interna 8081; `/actuator/prometheus` na porta pública 8080 retornou `404`.
  - fluxo fictício de OS criou métricas `garage_flow_service_orders_total`, transições, timers e `garage_flow_status_notifications_sent_total` via Mailpit.
  - scans da validação encontraram 0 ocorrências de documento completo, token, senha, correlationId ou orderId em métricas/logs sensíveis.

### Spec 003 — sessão 4: T020–T028 concluídas localmente

- Checkboxes T020–T028 marcados em `specs/003-observabilidade-datadog/tasks.md` somente após validação local.
- Evidência consolidada acrescentada em `docs/operations/observability-validation.md`, seção “Validação local US2 — manifests, Datadog Agent e desenho gateway (2026-12-03)”.
- Novos/alterados nesta frente:
  - `scripts/validate-k8s-observability.sh` — validação automatizada, atualmente **56 verificações aprovadas**;
  - `k8s/deployment.yaml` — unified service tags, opt-in do Admission Controller, tracer Java `v1.69.1`, anotações AD v2 de logs/OpenMetrics, `DD_LOGS_INJECTION=true`, `DD_TRACE_REQUEST_HEADER_TAGS`/`DD_TRACE_RESPONSE_HEADER_TAGS` somente `x-correlation-id:correlation_id`;
  - `k8s/service.yaml` — `http` 80/30080 preservado e `management` 8081/30081 adicionado somente para probes, health check interno e scraping dentro da VPC/cluster;
  - `k8s/datadog/values.yaml` — chart sem segredos, `apiKeyExistingSecret=datadog-credentials`, logs opt-in, APM socket Unix, eventos filtrados, `kubernetes_state_core`, Admission Controller opt-in, e process/orchestrator/image metadata/container lifecycle/remote configuration/CSPM/CWS desativados;
  - `k8s/datadog/secret.example.yaml` — somente placeholder `<DATADOG_API_KEY>`;
  - `docs/operations/datadog-agent-install.md` — permissões cluster-wide, instalação/remoção e autorização obrigatória;
  - `.github/workflows/ci.yml` e `infra/README.md` — deploy renderiza `tags.datadoghq.com/version`/`APP_VERSION` com a tag real da imagem;
  - `.gitignore` — ignora cópias locais `k8s/secret.yaml` e `k8s/datadog/secret.yaml`;
  - `infra/gateway.tf` — health check do target group usa explicitamente NodePort `30081`; tráfego de clientes segue em `30080`; SGs NLB↔nós restritos a `30080–30081`;
  - `infra/README.md` — integração AWS-Datadog para RDS/API Gateway/Lambda documentada como manual/fora do MVP Terraform.
- Versões revisadas/fixadas em 2026-12-03: Helm chart `datadog` **3.279.0**, Agent/Cluster Agent padrão do chart **7.84.6**, Java tracer **v1.69.1**.
- Validações já executadas: `scripts/validate-k8s-observability.sh` ✅; parse YAML com Ruby stdlib ✅; `helm template` local do chart 3.279.0 com os values ✅; `terraform fmt -check infra` ✅; `terraform -chdir=infra init -backend=false -input=false` + `validate` ✅; parse YAML do workflow ✅; `bash -n` do script ✅; scan de hex longos nos artefatos novos sem ocorrências ✅.
- **Não houve** `terraform apply`, `kubectl apply` em cluster real, instalação de Datadog Agent, alteração AWS/GitHub/Datadog ou escrita de segredos.

### Decisões técnicas da sessão 4 — não reabrir sem motivo

1. A lista OpenMetrics fica restrita e exata no manifest; novas métricas exigem revisão de cardinalidade/custo e ajuste do script. Counters são declarados **sem** `_total` porque o OpenMetrics do Agent 7.32+ trata esse sufixo como reservado; o endpoint Prometheus continua expondo os nomes com `_total`. As métricas customizadas são renomeadas para nomes curtos dentro do namespace `garage_flow` (por exemplo, `garage_flow.service_orders.count`).
2. O endpoint OpenMetrics usa explicitamente `http://%%host%%:8081/actuator/prometheus`; nunca a porta pública `8080`.
3. A versão base `dev` em `tags.datadoghq.com/version`/`APP_VERSION` é só placeholder local/versionado; pipeline/manual substituem pela tag real da imagem. Não usar `latest`.
4. A integração AWS-Datadog fica fora do MVP por segurança/state/permissões; a lacuna de RDS/API Gateway/Lambda no Datadog deve ser declarada em T029 se ainda não houver autorização/desenho aprovado.
5. A rota `$default` do API Gateway pode encaminhar caminhos desconhecidos ao backend, mas não há rota/integração dedicada de actuator e `/actuator/prometheus` não escuta na porta pública; documentação deve preservar essa precisão sem afirmar bloqueio total na borda.
6. `remoteConfiguration` permanece desativado na validação controlada; Admission Controller segue opt-in (`mutateUnlabelled=false`) e `failurePolicy=Ignore`.
7. Pendência técnica original de histogramas foi resolvida na sessão 5: buckets estão habilitados e cobertos por teste. Não remover essas configurações sem substituir a estratégia de percentis e atualizar dashboards/documentação.

### Correções/decisões técnicas da sessão 3 — não reabrir sem motivo

1. **Falhas dos testes novos corrigidas**:
   - `ObservabilityActuatorIntegrationTest` usa `@AutoConfigureTestRestTemplate` do pacote Spring Boot 4 `org.springframework.boot.resttestclient.autoconfigure`; `build.gradle` tem `testImplementation 'org.springframework.boot:spring-boot-restclient'`.
   - `CorrelationIdFilter` implementa `Ordered.HIGHEST_PRECEDENCE` para preservar `X-Correlation-ID` também em respostas 401/403 da cadeia de segurança.
   - `/actuator/prometheus` foi adicionado a `permitAll()` em `SecurityConfiguration.kt` porque a cadeia de segurança também se aplica à porta de management.
   - O customizer de logs JSON é `ObservabilityStructuredLoggingJsonCustomizer` registrado pela propriedade `logging.structured.json.customizer` em `application.properties` — **não** deve virar bean comum, pois o logging inicializa antes do ApplicationContext.
2. **Nome efetivo da métrica de criação**: usar `garage_flow_service_orders_total`.
   - O desenho inicial citava `garage_flow_service_orders_created_total`, mas `_created` é sufixo reservado pelo modelo Prometheus/OpenMetrics; o client Java sanitizava silenciosamente o nome base.
   - Código, testes, `observability/datadog/README.md`, `contracts/telemetry.md`, `contracts/dashboards.md`, `data-model.md` e `research.md` foram atualizados.
   - `MicrometerServiceOrderTelemetryTest` agora valida o scrape real com `PrometheusMeterRegistry` para impedir regressão dessa nomenclatura.
3. **Lacuna T017 fechada**: notificações criadas diretamente como `FAILED` por cliente sem e-mail agora incrementam `garage_flow_status_notifications_failed_total{error_type="recipient_missing"}`.
   - Implementado em `ServiceOrderPersistenceAdapter` com `INSERT ... ON CONFLICT ... RETURNING state,last_error`, evitando contagem duplicada em conflito/idempotência.
   - Coberto por `RecipientMissingTelemetryIntegrationTest`.
4. **Contrato de idempotência externo continua intocável**: o separador do hash em `DecideExternalQuotation.kt` DEVE permanecer `joinToString("\u0000")`. Nunca alterar.
5. **Arquitetura de telemetria mantida**: porta `ServiceOrderTelemetry`, adapter `MicrometerServiceOrderTelemetry` que nunca propaga exceção, helper `lifecycleTransitioned`; tags somente com enums controlados; nenhum ID/documento/correlationId como label.
6. `DecideQuotation` (approve/reject pelo canal do cliente) **não** emite transição de status e por isso não recebeu `lifecycleTransitioned`; isso é consistente com T015. Decisões externas seguem cobertas por T016.

### Estado Docker local após a validação

- `.env` foi criado a partir de `.env.example` e está ignorado pelo git; contém somente valores locais de exemplo.
- `docker compose down` foi executado ao final da validação; containers `garage-flow-*` não estão rodando.
- O volume local `garage-flow_postgres-data` foi preservado e contém dados fictícios da validação.
- Os containers legados `tech-challenge-*` do clone antigo estavam ocupando 8080/5432/8025, foram parados temporariamente e depois reiniciados. Não use nem apague o clone antigo `/Users/yasminramosnovoa/IdeaProjects/tech-challenge`.

### Spec 004 — estado resumido

- T003 baseline: `docs/operations/phase-3-baseline.md` ✅
- T004 backup Terraform state: **procedimento pronto, execução BLOQUEADA** — profile AWS `garage-flow` precisa ser reautenticado na conta **361659539017**. Script: `infra/scripts/backup_terraform_state.sh`.
- T005 auditoria de segredos: `docs/operations/repo-split-secret-audit.md` ✅
- T006 templates RFC/ADR: `docs/architecture/rfc/`, `docs/architecture/adr/` ✅
- T007 contratos entre repos: `docs/architecture/phase-3-repo-contracts.md` ✅
- T008 threat model CPF: `docs/security/cpf-auth-threat-model.md` ✅
- T009 repositórios GitHub: **CONCLUÍDA com autorização do responsável**:
  - `https://github.com/IagoNovoaAntunes2001/garage-flow-auth-lambda`
  - `https://github.com/IagoNovoaAntunes2001/garage-flow-infra-kubernetes`
  - `https://github.com/IagoNovoaAntunes2001/garage-flow-infra-database`
  - todos públicos, com `main`+`develop` e README inicial.
- T053 (fundação local/US1 da spec 003 vista pela spec 004): **CONCLUÍDA** e checkbox marcado após T001–T019 da spec 003.
- Checkboxes atualizados em `specs/004-fase-3-corporativa/tasks.md`: T003, T005–T009 e T053. T004 continua desmarcado/bloqueado.
- Próximos passos spec 004 quando autorizado/na trilha: T010 proteções de branch nos 4 repos, T011 acesso `soat-architecture`, T012 skeletons CI/CD. Não executar alterações GitHub sem confirmação explícita.

### Pendências externas (NÃO executar sem confirmação explícita)

1. Reautenticação AWS (`aws login --profile garage-flow`, escolhendo a conta **361659539017**) para executar o backup do Terraform state (spec 004 T004).
2. Qualquer alteração em GitHub (proteções, convites, workflows fora do repo local), AWS, Kubernetes real ou Datadog real.
3. Recursos DossiVerde são intocáveis.

### Próximo passo recomendado na spec 003

T030–T032, T035–T037 e T041–T043 estão concluídas localmente. Não repetir essa implementação. O próximo passo seguro é revisão humana/PR dos artefatos versionados. As frentes T029, T033, T034 e T038–T040 continuam bloqueadas porque exigem cluster/conta Datadog/canal externo/falha controlada autorizados.

Se autorizado no futuro, executar primeiro a validação controlada de T029 e confirmar nomes/tags/consultas; somente depois aplicar dashboards (T033), validar evidências (T034), aplicar monitores/canal (T038/T039) e realizar falha controlada (T040).

### Comandos úteis atuais

```sh
git status --short --branch
scripts/validate-k8s-observability.sh
./gradlew clean test
./gradlew build koverVerify
cp .env.example .env  # se necessário recriar o .env local
docker compose up --build -d
docker compose down   # preserva o volume postgres-data
```

---

# Handoff original — 2026-12-03 (contexto histórico, decisões confirmadas seguem válidas)

## Estado atual

O mapeamento da fase 3 completa foi criado no formato Spec Kit, mas **nenhuma implementação foi iniciada**. Não houve commit, push, build, deploy, criação de repositórios, alteração AWS/Kubernetes/Datadog, migração de Terraform state ou escrita de segredos.

Os artefatos estão no working tree como **untracked/não commitados**. Não apague, não faça reset e não use `git clean`.

## Leitura obrigatória

### Programa completo da fase 3

1. `specs/004-fase-3-corporativa/spec.md`
2. `specs/004-fase-3-corporativa/gap-analysis.md`
3. `specs/004-fase-3-corporativa/repo-inventory.md`
4. `specs/004-fase-3-corporativa/plan.md`
5. `specs/004-fase-3-corporativa/tasks.md`

### Fatia detalhada de observabilidade/Datadog

1. `docs/operations/datadog-account.md`
2. `specs/003-observabilidade-datadog/spec.md`
3. `specs/003-observabilidade-datadog/plan.md`
4. `specs/003-observabilidade-datadog/research.md`
5. `specs/003-observabilidade-datadog/tasks.md`

## O que já existe hoje

- Aplicação Kotlin/JVM 17, Spring Boot, modular monolith, PostgreSQL/Flyway, Docker Compose, Dockerfile e testes.
- Infraestrutura Terraform monolítica em `infra/`: VPC, EKS, RDS PostgreSQL privado, ECR, API Gateway opcional, NLB/VPC Link, Lambda authorizer, runners CodeBuild, Karpenter e secrets.
- Manifests Kubernetes em `k8s/`, incluindo deployment/service/HPA e material Karpenter.
- Workflow CI/CD em `.github/workflows/ci.yml` com build/test/coverage, testes Python do authorizer, scan Trivy e deploy condicional na `main`.
- Proteções remotas em `main` e `develop`: checks `build` e `branch-policy`, enforce admins, sem force push/deletion.
- Documentação arquitetural e de domínio da fase 2 em `docs/`.
- Modelo `Document` valida CPF/CNPJ e `Customer` possui documento/ativo, mas o login atual é de administrador por username/password.
- `infra/authorizer/handler.py` valida JWT ADMIN existente; **não** autentica por CPF, não consulta cliente e não emite JWT de cliente.
- Spec detalhada de observabilidade em `specs/003-observabilidade-datadog/` com T001–T051; T001/T002 já marcadas.

## Gaps principais encontrados

1. Ainda existe apenas o repositório `garage-flow`; não existem os outros três repositórios exigidos.
2. CI/CD está acoplado ao monorepo; não há pipelines independentes por repositório.
3. Deploy automático foi identificado para `main`, mas não há trilha clara de homologação em `develop`.
4. API Gateway existe, mas o fluxo oficial de autenticação CPF/serverless/JWT ainda não existe.
5. Terraform está em state único `garage-flow/terraform.tfstate`; dividir por cópia simples causaria recriação. É obrigatório backup e migração/importação controlada.
6. Observabilidade está especificada, mas logs JSON, Prometheus, tracing, dashboards e alertas ainda não estão implementados.
7. Não há série formal de RFCs/ADRs nem documento completo de justificativa do banco/modelo relacional/diagrama ER.
8. Vídeo final, PDF do portal e evidência de acesso de `soat-architecture` ainda não existem.
9. Na consulta atual, somente `IagoNovoaAntunes2001` aparece como colaborador do repositório existente.
10. Notificações serverless ainda não existem — decisão confirmada de implementá-las (T075–T081), mas aplicação hoje usa outbox SMTP/Mailpit.

## Mapa-alvo dos quatro repositórios

Nomes CONFIRMADOS, ainda não criados:

| Repositório | Papel |
| --- | --- |
| `garage-flow-auth-lambda` | functions serverless: autenticação CPF/emissão JWT, authorizer do gateway e notificações serverless; testes, empacotamento e CI/CD próprios |
| `garage-flow-infra-kubernetes` | VPC, EKS, nodes/Karpenter, ECR, API Gateway, NLB/VPC Link e plataforma Terraform |
| `garage-flow-infra-database` | RDS, subnet/security groups de banco, secrets/backup e CI/CD Terraform |
| `garage-flow` | aplicação Kotlin, Dockerfile, testes, manifests de workload Kubernetes, documentação/API e observabilidade |

Detalhes e contratos estão em `specs/004-fase-3-corporativa/repo-inventory.md`.

## Decisões CONFIRMADAS pelo responsável em 2026-12-03

1. Nomes dos repositórios seguem o padrão proposto; cada repo recebe apenas o conteúdo do seu escopo, **sem duplicar código/infra entre repositórios**.
2. `develop` = homologação e `main` = produção.
3. `garage-flow` continua como repositório da aplicação.
4. Homologação/produção compartilham cluster EKS e instância RDS física com isolamento lógico (namespaces, bancos lógicos, credenciais, secrets).
5. Autenticação segue **API Gateway + Lambda authorizer**: a function serverless gera o token JWT no endpoint público de login; o authorizer do gateway valida os tokens nas rotas protegidas.
6. Notificações serão **implementadas como serverless** (eventos + function + serviço de email gerenciado) — ver T075–T081 da spec 004.
7. Recursos existentes serão migrados conforme a estratégia das fases 2/3 do plano — **sem duplicar recursos entre states**.
8. Conta Datadog `dossiverde` será usada inicialmente para validação acadêmica com segregação/guardrails, sem garantia de custo zero após trial.

Decisões ainda abertas, mas não bloqueantes para o início: canal de alertas Datadog e confirmação manual da expiração do trial.

## Lacuna técnica importante de observabilidade

`CorrelationIdFilter` gera/propaga `X-Correlation-ID`, mas remove o valor do MDC antes de emitir o log final `http_request`. Assim, o log HTTP atual pode não conter `correlationId`. Isso está registrado em `specs/003-observabilidade-datadog/research.md` e tratado na T006 da spec 003.

## Ordem segura recomendada

1. Executar T003–T008 da spec 004 (baseline, backup de state, auditoria de segredos, templates RFC/ADR, contratos entre repos, threat model).
2. Criar os três novos repositórios, proteger branches e adicionar `soat-architecture` (T009–T013) — decisões já confirmadas; ainda assim valide com o responsável imediatamente antes da criação por ser ação externa.
3. Separar primeiro banco e depois infra Kubernetes, sempre validando `terraform plan` sem destroy/recreate inesperado e sem duplicar recursos entre states.
4. Implementar/testar Lambda CPF + authorizer e adaptar autorização da aplicação.
5. Implementar notificações serverless (T075–T081).
6. Implementar observabilidade local da spec 003 antes de mexer em cluster/Datadog real.
7. Completar documentação, vídeo e PDF final somente quando os fluxos estiverem funcionando.

## Comandos úteis

```sh
git status --short --branch
./gradlew clean test
./gradlew build koverVerify
docker compose up --build
```

Não execute criação de repositórios, alterações de proteção, Terraform apply/state mv, deploy Kubernetes, instalação Datadog Agent ou publicação de vídeo sem autorização explícita.

---

## Prompt pronto para nova sessão

```text
Estamos continuando a fase 3 completa do Garage Flow — retomada da sessão 4.

GUARDRAIL PERMANENTE: se em determinado momento o contexto ficar cheio, pare o
trabalho em estado estável, atualize `docs/development/phase-3-full-handoff.md`
com o estado exato e me avise para partirmos para outra sessão.

Trabalhe apenas em:
`/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow`

Branch esperada:
`feature/fase3-observabilidade-datadog`

Não use nem apague o clone antigo:
`/Users/yasminramosnovoa/IdeaProjects/tech-challenge`

Leia primeiro, nesta ordem:
1. `docs/development/phase-3-full-handoff.md` — especialmente a seção
   "Estado atual — LEIA PRIMEIRO" da sessão 5 e as decisões técnicas das sessões 3/4/5.
2. `docs/operations/observability-validation.md`
3. `specs/003-observabilidade-datadog/tasks.md` (T029/T033/T034/T038+; demais fatias locais já concluídas)
4. `specs/003-observabilidade-datadog/contracts/dashboards.md`,
   `contracts/alerts.md` e `contracts/telemetry.md`

Importante:
- O trabalho já foi commitado e a branch publicada. Ainda assim, valide
  `git status --short --branch` antes de mexer; não apague, não faça reset e
  não use `git clean` em trabalho alheio.
- Não altere recursos reais de AWS, Kubernetes, GitHub ou Datadog sem
  autorização explícita. Não escreva segredos no repositório. DossiVerde intocável.
- Antes de mexer em código, valide `git status` e confirme workspace/branch.
- Spec 003 T001–T028 e T030–T032/T035–T037/T041–T043 já estão concluídas e
  validadas localmente; não refazer sem motivo.
- T029, T033, T034 e T038–T040 permanecem bloqueadas até autorização explícita
  porque exigem cluster, conta Datadog, canal externo, aplicação real ou falha
  controlada.

Primeiro passo recomendado: revisar o trabalho publicado e, somente com nova
autorização explícita, iniciar T029. Antes de aplicar dashboards/monitores ou
configurar canais, confirmar nomes/tags/consultas na validação controlada.

Pendência externa bloqueada aguardando o responsável: reautenticação AWS na
conta 361659539017 para backup do Terraform state (spec 004 T004).
```
