# Validação de observabilidade — spec 003

## Validação local T019 — quickstart itens 1–5

**Data/horário**: 2026-12-03T20:49:17Z–2026-12-03T20:49:18Z
**Ambiente**: `local`, sem credenciais Datadog e sem alteração em AWS/Kubernetes real
**Resultado**: **SUCESSO**

### Ambiente executado

- Workspace: `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow`
- Branch: `feature/fase3-observabilidade-datadog`
- Docker Compose local com PostgreSQL 16, Mailpit e backend
- Imagem validada: `sha256:45b84cb5db9fcd775e62dd052ceb2c43521edb1f09ae1cbb75568cdda88b43a9`
- Portas locais: aplicação `8080`, management `8081`
- Tags estruturadas observadas nos logs: `service=garage-flow`, `env=local`, `version=dev`
- Dados de negócio usados: fictícios e gerados para a validação; documentos, tokens e senhas não são reproduzidos neste relatório

> Nota operacional: os containers legados `tech-challenge-*` do clone antigo ocupavam as portas locais e foram apenas parados temporariamente para a validação. Nenhum volume/dado foi removido. Ao final, os containers `garage-flow-*` da validação foram removidos com `docker compose down` (volume local preservado) e os containers legados foram reiniciados.

### Item 1 — testes automatizados

| Comando | Resultado |
| --- | --- |
| `./gradlew clean test` | **BUILD SUCCESSFUL** — 129 testes, 0 falhas, 0 erros, 1 skipped |
| `./gradlew build koverVerify` | **BUILD SUCCESSFUL** — verificação de cobertura mínima de 80% executada sem violação |

### Item 2 — aplicação local

Comando executado:

```sh
cp .env.example .env
docker compose up --build -d
```

Estado observado:

```text
garage-flow-backend-1    healthy
garage-flow-mailpit-1    healthy
garage-flow-postgres-1   healthy
```

### Item 3 — correlação e log estruturado

Requisição de validação sem credencial real:

```sh
curl -i -X POST \
  -H 'Content-Type: application/json' \
  -H 'X-Correlation-ID: obs-local-001' \
  -d '{}' \
  http://localhost:8080/api/v1/auth/token
```

Evidências registradas:

```text
item3_auth_invalid_status=400
item3_correlation_response=obs-local-001
item3_structured_log_correlation_matches=1
item3_log_fields=service=garage-flow env=local version=dev correlationId=obs-local-001 message_has_http_request=True
```

O corpo vazio propositalmente não contém senha real. A resposta foi de validação (`400`), mas preservou o mesmo `X-Correlation-ID`, como esperado pelo quickstart.

### Item 4 — canal interno de management

Evidências registradas:

```text
item4_health_management_status=UP
item4_prometheus_management_http=200
item4_prometheus_public_http=404
```

Interpretação:

- `/actuator/health` respondeu `UP` na porta interna `8081`;
- `/actuator/prometheus` respondeu `200` somente na porta interna `8081`;
- `/actuator/prometheus` na porta pública `8080` retornou `404`, confirmando que o endpoint de métricas não é exposto pela aplicação pública local.

### Item 5 — fluxo controlado de OS, métricas e privacidade

Fluxo executado com dados fictícios:

1. autenticação administrativa local, sem impressão do token;
2. criação de serviço de catálogo fictício;
3. criação de cliente fictício com e-mail fictício;
4. criação de veículo fictício;
5. criação de ordem de serviço;
6. transição `RECEIVED -> IN_DIAGNOSIS`;
7. transição `IN_DIAGNOSIS -> AWAITING_APPROVAL`.

Evidências registradas:

```text
item5_admin_auth=ok_token_nao_impresso
item5_service_order_created=ok
item5_transition_diagnosis=IN_DIAGNOSIS
item5_transition_awaiting_approval=AWAITING_APPROVAL
item5_metric_created=garage_flow_service_orders_total 1.0
item5_metric_transition_received_to_diagnosis=garage_flow_service_order_status_transitions_total{from_status="RECEIVED",to_status="IN_DIAGNOSIS"} 1.0
item5_metric_transition_diagnosis_to_approval=garage_flow_service_order_status_transitions_total{from_status="IN_DIAGNOSIS",to_status="AWAITING_APPROVAL"} 1.0
item5_metric_duration_received=garage_flow_service_order_status_duration_seconds_count{status="RECEIVED"} 1
item5_metric_duration_in_diagnosis=garage_flow_service_order_status_duration_seconds_count{status="IN_DIAGNOSIS"} 1
item5_metric_notifications_sent=garage_flow_status_notifications_sent_total 1.0
item5_metric_sensitive_or_high_cardinality_matches=0
item5_log_sensitive_matches=0
```

A métrica de notificação enviada foi observada com Mailpit local. A contagem `1.0` confirma pelo menos um envio dentro da janela de observação; o worker processa a fila de forma incremental.

### Decisão de nomenclatura confirmada na validação

O planejamento inicial citava `garage_flow_service_orders_created_total`, mas `_created` é sufixo reservado pelo modelo Prometheus/OpenMetrics. O client Java sanitiza esse sufixo do nome base, o que produzia uma divergência silenciosa. A implementação agora usa deliberadamente:

```text
garage_flow_service_orders_total
```

O contrato em `specs/003-observabilidade-datadog/contracts/telemetry.md`, o modelo em `data-model.md` e o README de convenções foram atualizados para esse nome efetivo.

### Verificações de segurança/privacidade executadas

- métricas customizadas não continham CPF/documento completo, ID da OS, tracking token, correlation ID ou senha local;
- logs da validação não continham CPF/documento completo, tracking token, JWT ou senha local;
- nenhum identificador de entidade foi usado como label de métrica;
- nenhum segredo foi escrito neste relatório ou nos artefatos versionados.

### Limitações e pendências

- Esta validação cobre somente os itens locais 1–5 do quickstart.
- Tracing/APM Datadog, dashboards, monitores, métricas Kubernetes e integrações AWS continuam pendentes das fases US2+ e exigem autorização explícita.
- A simulação de exportação indisponível do quickstart item 6 é coberta por regressão automatizada (`TelemetryFailureRegressionTest`), mas não faz parte do escopo T019 itens 1–5.

---

## Validação local US2 — manifests, Datadog Agent e desenho gateway (2026-12-03)

Escopo executado: somente T020–T028 em arquivos locais/versionados. **Nenhum** agente Datadog foi instalado, nenhum `kubectl apply` em cluster real foi executado, nenhum `terraform apply` foi executado e nenhuma integração AWS/Datadog foi criada. T029 permanece bloqueada até autorização explícita.

### T020 — validação automatizada de manifests

Comando executado:

```sh
scripts/validate-k8s-observability.sh
```

Resultado:

```text
Validação de observabilidade Kubernetes aprovada (56 verificações).
```

O script valida labels unificadas, ausência de `latest`, tracer Java fixado, endpoint OpenMetrics restrito à porta `8081`, lista aprovada de métricas, `max_returned_metrics=2000`, anotação de logs, `DD_LOGS_INJECTION`, tagueamento restrito de `x-correlation-id` como `correlation_id`, probes na porta nomeada `management`, separação dos NodePorts `30080/30081`, configuração mínima do Agent e ausência de chaves literais. Ele também impede wildcard irrestrito e exige que counters sejam declarados sem o sufixo `_total`, conforme o comportamento do OpenMetrics no Agent 7.32+; no endpoint Prometheus os nomes continuam expostos com `_total`.

### T021/T022 — Deployment, Service e management

Artefatos atualizados:

- `k8s/deployment.yaml` recebeu `tags.datadoghq.com/env|service|version`, opt-in explícito do Admission Controller, tracer Java `v1.69.1`, anotação de logs e anotação OpenMetrics AD v2 no container `backend`;
- o scrape usa `http://%%host%%:8081/actuator/prometheus` e somente a lista de métricas aprovada; histogramas são enviados como distribuições;
- `APP_ENV`/`APP_VERSION` acompanham os valores de observabilidade e o pipeline/manual de deploy substitui `dev` pela tag real da imagem;
- `k8s/service.yaml` mantém tráfego público interno em `80 -> http/30080` e adiciona `8081 -> management/30081` apenas para probes, health check interno e scraping dentro da VPC/cluster;
- `/actuator/prometheus` continua fora da porta pública `8080` da aplicação.

### T023–T026 — Datadog Agent, secret de exemplo e instalação documentada

Artefatos criados:

- `k8s/datadog/values.yaml`: chart sem segredos, `apiKeyExistingSecret=datadog-credentials`, logs opt-in, APM por socket Unix, eventos filtrados, `kubernetes_state_core`, Admission Controller opt-in e produtos fora do MVP desativados;
- `k8s/datadog/secret.example.yaml`: somente placeholder `<DATADOG_API_KEY>` na chave `api-key`;
- `docs/operations/datadog-agent-install.md`: versões fixadas, permissões cluster-wide, autorização obrigatória, instalação/remoção e verificação operacional;
- `.gitignore`: passa a ignorar cópias locais `k8s/secret.yaml` e `k8s/datadog/secret.yaml` para reduzir risco de commit acidental.

Versões revisadas em 2026-12-03:

```text
helm chart datadog=3.279.0
datadog agent/cluster agent padrão do chart=7.84.6
java tracer admission controller=v1.69.1
```

Validações locais executadas:

```sh
ruby -e 'require "yaml"; %w[k8s/deployment.yaml k8s/service.yaml k8s/datadog/values.yaml k8s/datadog/secret.example.yaml].each { |f| YAML.load_file(f) }'
helm template datadog-agent datadog --repo https://helm.datadoghq.com --version 3.279.0 --namespace datadog --values k8s/datadog/values.yaml
```

Resultados relevantes do render local do Helm:

```text
daemonset=True
cluster_agent=True
apm_socket=True
logs_enabled=True
collect_all_false=True
no_process_container=True
admission_enabled=True
mutate_unlabelled_false=True
kubernetes_state_core=True
```

### T027 — integração AWS-Datadog

Decisão registrada em `infra/README.md`: a integração AWS-Datadog para RDS/API Gateway/Lambda fica **manual e fora do MVP Terraform**. Motivos: chaves externas não versionáveis, necessidade de role de integração com menor privilégio revisado, organização Datadog compartilhada e risco de acoplar uma dependência externa ao state atual antes da separação de repositórios.

Consequência formal: métricas Datadog de RDS/API Gateway/Lambda continuam uma lacuna até autorização e desenho/aplicação controlados. Logs/métricas nativos desses serviços permanecem na AWS/CloudWatch, fora do Datadog, e isso deve ser declarado se T029 for autorizada antes da integração.

### T028 — health check/target group sem exposição pública de métricas

`infra/gateway.tf` foi ajustado somente no desenho versionado:

- tráfego de clientes permanece no target group `30080`;
- health check HTTP `/actuator/health/readiness` passa a usar explicitamente o NodePort `30081` da porta de management;
- security groups entre NLB interno e nós foram ajustados para o intervalo restrito `30080–30081`;
- nenhuma rota/integração dedicada do API Gateway foi criada para `/actuator/prometheus`; se a rota `$default` encaminhar esse caminho como desconhecido, o endpoint continua indisponível porque Actuator não escuta na porta pública da aplicação.

Validações Terraform locais:

```sh
terraform fmt -check infra
terraform -chdir=infra init -backend=false -input=false
terraform -chdir=infra validate -no-color
```

Resultado:

```text
terraform fmt ok
Success! The configuration is valid.
```

### Pendências e limitações desta fatia

- T029 continua bloqueada: exige autorização explícita para instalar agente, implantar/reiniciar workload e observar conta Datadog real.
- A injeção de traces por Admission Controller foi validada somente por render/configuração local; a mutação real de pods depende do cluster autorizado.
- A correlação completa logs/traces no backend Datadog depende de T029 e será documentada com limitações em T043.
- Métricas de RDS/API Gateway/Lambda no Datadog dependem da decisão futura sobre integração AWS-Datadog ou configuração manual autorizada.
- Antes dos dashboards de T030/T031, confirmar se os timers Micrometer expõem buckets de histograma; se não expuserem, habilitar percentis/histograma na aplicação com teste. `histogram_buckets_as_distributions` não cria distribuições quando o scrape não contém buckets.

---

## Validação local US3/US4/US5 — dashboards, monitores, runbooks, performance, custo e tracing (2026-12-03)

Escopo executado: somente T030–T032, T035–T037 e T041–T043 em arquivos locais/versionados, além da correção prévia de histogramas necessária para prometer percentis. **Nenhum** dashboard/monitor foi aplicado, nenhum canal externo foi configurado, nenhum agente foi instalado, nenhum recurso AWS/Kubernetes/Datadog real foi alterado e nenhum segredo foi escrito. T029, T033, T034 e T038–T040 permanecem bloqueados por exigirem conta/cluster autorizados ou falha controlada externa.

### Histogramas necessários a p50/p95

Pendência técnica da sessão 4 fechada: os timers Micrometer não expunham buckets por padrão. Foram configurados buckets deliberados em `src/main/resources/application.properties`:

- `http.server.requests`: `50ms,100ms,200ms,500ms,1s,2s,5s`;
- `garage.flow.service.order.status.duration`: `30s,1m,5m,15m,1h,4h,8h,24h,48h`.

Teste de regressão adicionado em `ObservabilityActuatorIntegrationTest` confirmando que o scrape interno contém `http_server_requests_seconds_bucket` e `garage_flow_service_order_status_duration_seconds_bucket`. Isso permite que o Agent converta buckets em distribuições; `collect_counters_with_distributions` permanece desativado e as consultas usam `count:`/`p95:` sobre a distribuição.

### Artefatos criados

- `observability/datadog/dashboard-operacao.json` — dashboard `Garage Flow — Operação` com tráfego, erros, latência p50/p95, pods, uptime, restarts, CPU/memória e lacuna explícita de RDS/API Gateway/Lambda;
- `observability/datadog/dashboard-ordens-servico.json` — dashboard `Garage Flow — Ordens de serviço` com volume diário, transições, duração média/p95, decisões externas, notificações e integrações;
- `docs/operations/datadog-dashboards.md` — procedimento de validação, aplicação/exportação controlada, reconciliação de drift e remoção somente autorizada;
- `observability/datadog/monitors.json` — nove definições versionadas cobrindo as condições obrigatórias do contrato, com canal externo intencionalmente pendente de T038;
- `docs/operations/runbook-os-processing-failures.md` — resposta inicial a falhas de notificação/integração;
- `docs/operations/runbook-application-health.md` — resposta inicial a indisponibilidade, latência, erros, saturação, restarts e ausência de telemetria;
- `docs/operations/observability-performance.md` — medição local e limitações;
- `docs/operations/datadog-cost-cardinality-review.md` — lista aprovada, tetos de cardinalidade e guardrails de custo;
- `docs/operations/datadog-tracing.md` — arquitetura de tracing, sampling padrão, correlação e limitações;
- `src/test/kotlin/com/example/techchallenge/serviceorder/application/ObservabilityPerformanceMeasurementTest.kt` — medição opt-in reproduzível, fora do gate normal de CI.

### Validações executadas

| Comando/verificação | Resultado |
| --- | --- |
| parse `python3 -m json.tool` dos dois dashboards e de `monitors.json` | aprovado |
| validação estrutural local de dashboards/monitores/docs | aprovada — títulos com prefixo, variáveis `env/service/version`, sinais obrigatórios, runbooks referenciados, sem destinatário externo e sem IDs/cardinalidade proibida nas consultas |
| `scripts/validate-k8s-observability.sh` | **aprovado — 56 verificações** |
| teste específico `ObservabilityActuatorIntegrationTest` | **BUILD SUCCESSFUL**, incluindo buckets de histograma |
| `./gradlew clean test` | **BUILD SUCCESSFUL** — 131 testes, 0 falhas, 0 erros, 2 skipped |
| `./gradlew build koverVerify` | **BUILD SUCCESSFUL**, gate de cobertura executado sem violação |
| `git diff --check` | sem problemas de whitespace |
| scan local dos artefatos novos | 0 hex longos suspeitos, 0 segredos de teste, 0 chaves/canais gravados |

Os dois testes skipped são medições opt-in controladas por variáveis de ambiente, não falhas da suíte.

### Medição local de performance

Comandos opt-in executados:

```sh
OBSERVABILITY_PERFORMANCE=true ./gradlew --no-daemon test --tests 'com.example.techchallenge.serviceorder.application.ObservabilityPerformanceMeasurementTest' -Pkotlin.compiler.execution.strategy=in-process
PHASE2_PERFORMANCE=true ./gradlew --no-daemon test --tests 'com.example.techchallenge.serviceorder.api.ServiceOrderLifecycleIntegrationTest.measure*' -Pkotlin.compiler.execution.strategy=in-process
```

Resultados registrados:

```text
OBSERVABILITY_PERF batches=5 operationsPerBatch=2000 instrumentedNsPerOp=207 noopNsPerOp=29 overheadNsPerOp=178
PHASE2_PERFORMANCE orders=10000 samples=50 pageSize=20 p95Ms=15
```

Interpretação: overhead unitário estimado de **178 ns por chamada de telemetria** na medição local não-JMH; listagem priorizada com 10.000 OS manteve **p95 de 15 ms**, igual à medição da fase 2 e abaixo do alvo preliminar de 500 ms. Isso não substitui medição em EKS com Agent/tracer reais; ver limitações em `docs/operations/observability-performance.md`.

### Limitações e pendências desta fatia

- Nomes/tags Datadog e queries complexas dos monitores ainda precisam ser validados na conta real em T029/T033/T038, especialmente taxa 5xx com volume mínimo e `monotonic_diff` de restarts.
- Dashboards/monitores não foram aplicados; não há IDs/links reais nem evidência visual capturada.
- Métricas AWS no Datadog continuam lacuna até integração manual autorizada.
- Correlação completa de traces, comportamento do Admission Controller, sampling real e correlação ponta a ponta serão validados somente em T029.
- O canal de alerta permanece indecidido e nenhum destinatário foi gravado nos monitores versionados.

---

## Correção local dos achados estáticos da sessão 6 (2026-12-03)

Escopo executado: fatia corretiva local recomendada antes de T029/T033/T038. **Nenhuma** ação em AWS, Kubernetes, GitHub ou Datadog real foi executada nesta correção; nenhum segredo foi escrito. T029 e as demais validações externas continuam exigindo execução controlada autorizada.

### Correções aplicadas

1. `k8s/deployment.yaml` agora possui `tags.datadoghq.com/env|service|version` tanto no metadata do Deployment quanto no template do pod, alinhando-se à configuração completa de Unified Service Tagging da Datadog.
2. `k8s/hpa.yaml` agora possui as mesmas labels no metadata do HPA para que métricas `kubernetes_state.hpa.*` possam carregar `env/service/version`. O workflow CI e o procedimento manual em `infra/README.md` passaram a renderizar o placeholder `dev` do HPA para a tag real da imagem, assim como já ocorria no Deployment.
3. `observability/datadog/dashboard-operacao.json` agora cobre CPU/memória versus request **e limit**, além de widget de HPA com réplicas atuais, desejadas, mínimas e máximas.
4. A query do monitor de latência em `observability/datadog/monitors.json` foi corrigida para `percentile(last_15m):p95:...`, conforme a forma documentada para evaluation aggregation percentil em métricas de distribuição.
5. `StatusNotificationWorker` passou a emitir log estruturado com `error_type=delivery_failed`, `exceptionType` e `notificationId` em falha de entrega. O runbook que consulta `@error_type:delivery_failed` agora corresponde a um campo real do log JSON; IDs técnicos continuam fora de métricas.
6. O pré-requisito de ativar/verificar “percentile aggregations” no Metrics Catalog para `garage_flow.http_server_requests_seconds` e `garage_flow.service_order_status_duration_seconds` foi documentado em `specs/003-observabilidade-datadog/quickstart.md` e `docs/operations/datadog-dashboards.md`. Se a ativação for necessária em T029, ela deve ser tratada como alteração externa autorizada e registrada.

### Validações locais executadas

| Comando/verificação | Resultado |
| --- | --- |
| `scripts/validate-k8s-observability.sh` | **aprovado — 65 verificações** |
| parse JSON dos dois dashboards e de `monitors.json` | aprovado |
| parse YAML de deployment/service/hpa/values/secret exemplo/workflow CI | aprovado |
| validação estrutural local dos dashboards | aprovada — widgets de CPU/memória incluem limits e widget HPA inclui current/desired/min/max |
| validação estrutural da query de latência | aprovada — inicia com `percentile(last_15m):p95:` |
| `./gradlew --no-daemon compileKotlin compileTestKotlin -Pkotlin.compiler.execution.strategy=in-process` | **BUILD SUCCESSFUL** |
| `./gradlew --no-daemon test --tests 'com.example.techchallenge.serviceorder.api.ServiceOrderLifecycleIntegrationTest' -Pkotlin.compiler.execution.strategy=in-process` | **BUILD SUCCESSFUL**, incluindo regressão do campo JSON `error_type` |
| `./gradlew --no-daemon clean test -Pkotlin.compiler.execution.strategy=in-process` | **BUILD SUCCESSFUL** — 131 testes, 0 falhas, 0 erros, 2 skipped |
| `./gradlew --no-daemon build koverVerify -Pkotlin.compiler.execution.strategy=in-process` | **BUILD SUCCESSFUL**, gate de cobertura executado sem violação |
| `git diff --check` | sem problemas de whitespace |
| scan das linhas adicionadas no diff | 0 hex longos suspeitos, chaves, tokens ou segredos detectados |

### Limitações desta correção

- Os dashboards/monitores continuam não aplicados; consultas e nomes ainda precisam ser confirmados na conta autorizada em T029/T033/T038.
- A validação de schema por ferramenta interativa de widgets não foi usada nesta fatia; a validação foi estrutural/local. A aplicação em T033 deve validar eventuais erros de schema retornados pela API antes de considerar o painel aplicado.
- As tags do HPA/Deployment foram validadas estaticamente. A extração efetiva dessas labels pelo Datadog Agent/Kubernetes State Core depende da validação em cluster autorizado.
- Não houve rollout, instalação de Agent, ativação de percentile aggregations, criação/alteração de dashboards/monitores ou consulta mutadora externa.

---

## Validação controlada T029 — Kubernetes/Datadog em cluster local descartável (2026-12-03)

**Janela**: aproximadamente 23:05–23:32 UTC de 2026-12-03.
**Ambiente**: cluster Kubernetes local descartável `kind-garage-flow-obs` (kind v0.30.0, Kubernetes v1.34.0), sem custo AWS de compute. Helm chart Datadog `3.279.0`, Agent/Cluster Agent `7.84.6`, tracer Java `v1.69.1`, versão implantada `obs-validation-20261203`.

### Contexto, autorização e limitações da execução

- O projeto AWS original `361659539017` foi removido pelo responsável por custo. O projeto AWS atualmente acessível (`192813646576`) foi inventariado somente leitura em `us-east-2`: **sem** clusters EKS/ECS, repositórios ECR, instâncias RDS ou EC2. Não havia infraestrutura AWS existente que pudesse ser reutilizada para T029.
- Por decisão de custo do responsável, a validação foi executada em Kubernetes local kind. Isso valida a integração Kubernetes/Datadog, admission, unified tags, logs, métricas e traces, mas **não substitui** uma validação futura em EKS e não valida integração AWS-Datadog de RDS/API Gateway/Lambda. Essa lacuna permanece formalmente registrada.
- Adaptações exclusivas do ambiente local descartável: Secrets Store CSI foi substituído por um Secret Kubernetes comum montado no mesmo caminho; PostgreSQL foi executado efemeramente no cluster; `--set datadog.kubelet.tlsVerify=false` foi necessário somente para o kind; o kind não possui metrics-server, enquanto o EKS alvo provisiona esse add-on.
- A chave de API Datadog existente no cofre autorizado foi usada sem imprimir/copiar o valor para o repositório. Nenhuma chave foi commitada. Não havia application key disponível no inventário; o MCP Datadog da sessão permanece somente leitura.
- Nenhum recurso DossiVerde foi criado, alterado ou removido. Nenhum recurso AWS foi criado.

### Correções operacionais descobertas durante a validação

1. O chart `3.279.0` habilita **Datadog Operator** e **Remote Configuration** por padrão. `k8s/datadog/values.yaml` foi corrigido para desabilitar `datadog.operator.enabled=false` e também a chave preferencial `remoteConfiguration.enabled=false` de nível superior.
2. As labels `tags.datadoghq.com/env|service|version` no HPA/Deployment não aparecem automaticamente como tags nas métricas `kubernetes_state.*`. Foi necessário configurar `datadog.kubeStateMetricsCore.labelsAsTags` para mapear `tags_datadoghq_com_env|service|version` de `deployment` e `horizontalpodautoscaler` para `env/service/version`.
3. `scripts/validate-k8s-observability.sh` foi ampliado para cobrir essas condições e passou a validar **68 verificações**.
4. Em kind, o primeiro Agent entrou em `CrashLoopBackOff` por não conseguir resolver hostname via kubelet TLS. A documentação operacional foi ajustada: `datadog.kubelet.tlsVerify=false` é adaptação somente local e não deve ser usada em EKS sem revisão.

### Evidências de plataforma e instrumentação

| Item | Resultado observado |
| --- | --- |
| Helm release `datadog-agent` | revision 2 implantada com sucesso após valores corrigidos |
| Node Agent | `3/3 Running` |
| Cluster Agent | `1/1 Running` |
| Datadog Operator | **0 pods**, conforme desativação |
| Remote Configuration | `DD_REMOTE_CONFIGURATION_ENABLED=false` no Agent e Cluster Agent |
| Admission webhook | `failurePolicy=Ignore` |
| Deployment Garage Flow | rollout de 2 réplicas concluído |
| Init containers de instrumentação | `datadog-lib-java-init` e `datadog-init-apm-inject` presentes |
| Unified tags no workload | `DD_ENV=homologacao`, `DD_SERVICE=garage-flow`, `DD_VERSION=obs-validation-20261203` |
| APM | `DD_TRACE_AGENT_URL=unix:///var/run/datadog/apm.socket` |
| Headers de correlação | somente `x-correlation-id:correlation_id` em request/response |
| `/actuator/prometheus` público | `404` na porta pública `30080` |
| `/actuator/health` management | `200` na porta `30081` |
| `/actuator/prometheus` management | `200` na porta `30081` |
| Deployment/HPA | labels `env/service/version` presentes com `obs-validation-20261203` |

### Tráfego controlado

Foram geradas **45 requisições** com IDs `obs-validation-c-001` a `obs-validation-c-045`:

- 42 respostas `200`;
- 2 respostas `401` de autenticação inválida controlada;
- 1 resposta `201` de criação de OS;
- fluxo de OS executado até `DELIVERED`, incluindo decisão externa aprovada com token fictício local.

### Evidências em logs e traces

- Logs locais coletados dos pods: **51 linhas** contendo `obs-validation-c-*`; **51/51 eram JSON válido**; **51/51 tinham `correlationId`**; nenhuma continha senha fictícia, token de integração fictício ou documento completo usado no teste. As linhas locais também continham campos `dd.trace_id`, `dd.span_id`, `dd.service`, `dd.env` e `dd.version`.
- Datadog Logs: consulta `service:garage-flow env:homologacao @correlationId:obs-validation-c-*` retornou **51 logs**, todos com `correlationId` esperado, `service=garage-flow`, `env=homologacao`, `version=obs-validation-20261203` e **0 ocorrências dos termos sensíveis controlados**.
- Datadog APM/spans: consulta `service:garage-flow env:homologacao @correlation_id:obs-validation-c-*` retornou **31 spans indexados** com `correlation_id` iniciando por `obs-validation-c-`, `version=obs-validation-20261203` e tags `project:garage-flow`, `service:garage-flow`, `env:homologacao`; **0 ocorrências dos termos sensíveis controlados**.
- A leitura de spans usa somente spans indexados/retidos; portanto 31 é evidência de correlação, não total de requisições. O total de requisições deve ser medido por métricas, não pela amostra de spans.

### Evidências em métricas

Consultas executadas na janela de aproximadamente uma hora:

| Consulta | Evidência |
| --- | --- |
| `sum:garage_flow.service_orders.count{service:garage-flow,env:homologacao,version:obs-validation-20261203}` | 1 série, soma observada 4 (inclui tentativas controladas de roteiro antes do fluxo final) |
| `sum:garage_flow.service_order_status_transitions.count{service:garage-flow,env:homologacao}` | 1 série, soma observada 5 |
| `sum:garage_flow.service_order_external_decisions.count{service:garage-flow,env:homologacao}` | 1 série, soma observada 1 |
| `count:garage_flow.http_server_requests_seconds{service:garage-flow,env:homologacao}` | 1 série, máximo 45 por intervalo, confirmando as 45 requisições do roteiro |
| `avg:kubernetes.cpu.usage.total{service:garage-flow,env:homologacao,version:obs-validation-20261203,kube_container_name:backend}` | 1 série presente |
| `avg:kubernetes.memory.usage{service:garage-flow,env:homologacao,version:obs-validation-20261203,kube_container_name:backend}` | 1 série presente |
| `avg:kubernetes_state.hpa.current_replicas{service:garage-flow,env:homologacao,version:obs-validation-20261203,horizontalpodautoscaler:garage-flow}` | 1 série, valor 2 |
| `avg:kubernetes_state.hpa.min_replicas{...mesmo escopo...}` | 1 série, valor 2 |
| `avg:kubernetes_state.hpa.max_replicas{...mesmo escopo...}` | 1 série, valor 4 |
| `avg:kubernetes_state.hpa.desired_replicas{...mesmo escopo...}` | série presente, valor 0 no kind porque não há metrics-server; no EKS alvo o metrics-server é provisionado como add-on |

A tag correta do HPA em Kubernetes State Core é `horizontalpodautoscaler:garage-flow`; a forma legada `hpa:garage-flow` não retornou série.

### Percentis de distribuição — pré-requisito confirmado

- `garage_flow.http_server_requests_seconds` e `garage_flow.service_order_status_duration_seconds` **não possuem tag configuration** no Metrics Catalog nesta organização.
- Consultas `p50:`/`p95:` retornaram `missing_aggregation` para essas distribuições. Portanto o achado 5 está confirmado: é necessário habilitar `includePercentiles`/percentile aggregations antes de validar widgets/monitores percentis.
- A ativação **não** foi executada porque exige application key/autorização aplicável de escrita e o acesso MCP desta sessão é somente leitura. Ela permanece pré-requisito externo de T033/T038, com escopo restrito às duas métricas `garage_flow.*`.
- A forma `percentile(last_15m):p95:...` é sintaxe de evaluation aggregation de monitor, não uma query geral de Metrics Explorer; ela ainda precisa ser validada pela API/UI de monitores em T038. A query geral equivalente para exploração é `p95:...` após ativar percentis.

### Custo/uso

- Antes da validação, a consulta de uso retornou `ingested_spans` de 1.730.379 bytes na hora 17:00 UTC.
- Reconsulta em 2026-12-04 mostrou `ingested_spans` de 4.121.002 bytes na hora 23:00 UTC de 2026-12-03, contra aproximadamente 1,72–1,74 MiB/hora no baseline imediatamente anterior. O incremento bruto da hora de validação foi cerca de **2,39 MiB** de spans ingeridos, em organização compartilhada e com outras cargas potenciais; tratar como ordem de grandeza, não atribuição contábil exata.
- A hora 23:00 UTC também registrou apenas 8 spans indexados. O uso de custom timeseries permaneceu em 10 na janela pré-validação visível; não houve evidência de explosão de cardinalidade atribuível ao Garage Flow.
- O cluster kind é local e não gerou custo AWS. Nenhum host AWS foi adicionado. O Datadog recebeu telemetria de um host/container local durante a validação; a coleta foi interrompida no teste controlado T040 e o cluster permaneceu ligado por decisão do responsável.

### Critérios de falha avaliados

- Endpoint de métricas não ficou acessível pela porta pública da aplicação.
- Não foram encontrados segredos, tokens, documentos completos ou payloads sensíveis nos 51 logs/31 spans inspecionados.
- Métricas customizadas não usaram IDs de OS/correlação como label.
- Não houve mistura com produção: todo o tráfego usou `env=homologacao` e `version=obs-validation-20261203` em cluster local descartável.
- A coleta foi executada sem modificar recursos DossiVerde.

### Pendências após T029 local

1. Reexecutar T029 ou um complemento em EKS real quando houver projeto/infraestrutura AWS autorizada, para validar storage CSI, RDS/API Gateway/Lambda e comportamento real de rede/NodePort.
2. Habilitar percentile aggregations nas duas distribuições `garage_flow.*` com credencial/escopo autorizados; registrar horário e revalidar `p50/p95`.
3. Aplicar/validar dashboards em T033 somente com application key ou canal de escrita autorizado.
4. Validar sintaxe dos monitores e configurar canal externo em T038/T039; não inventar destinatário no repositório.
5. Remover ou desligar o cluster local descartável após confirmação do responsável se ele ainda estiver ativo.

---

## Validação controlada T040 — ausência e retorno de telemetria (2026-12-04)

**Ambiente**: mesmo cluster local descartável `kind-garage-flow-obs`, sem alteração em AWS/DossiVerde.

### Execução

1. Baseline com Datadog Agent saudável e métricas chegando normalmente.
2. Em `2026-12-04T04:39:21Z`, o DaemonSet `datadog-agent` foi temporariamente afastado do único nó por um `nodeSelector` impossível (`datadog-validation.garage-flow/disabled=true`). O workload Garage Flow continuou rodando; a falha controlada foi somente da coleta.
3. O teste pretendia uma janela mínima de dez minutos. A estação local ficou suspensa durante a noite, então a ausência efetiva foi maior que o planejado. Isso não alterou a causa controlada: enquanto o `nodeSelector` esteve ativo, havia **0 pods do node Agent** e nenhum agente local para coletar métricas/logs/traces.
4. Em `2026-12-04T15:09:44Z` o `nodeSelector` foi removido. O DaemonSet ficou pronto em `2026-12-04T15:10:14Z`, com `datadog-agent` `3/3 Running`.
5. Cinco requisições controladas de autenticação inválida (`obs-telemetry-return-001..005`) retornaram `401` entre `15:10:29Z` e `15:10:38Z`.

### Evidência Datadog

Consulta de CPU do workload com escopo `service:garage-flow,env:homologacao,version:obs-validation-20261203,kube_container_name:backend`:

| Janela UTC | Resultado |
| --- | --- |
| `04:30–04:45` | 14 pontos, último em `04:38:50Z` |
| `04:45–15:05` | **0 séries/pontos** durante a ausência controlada |
| `15:05–15:15` | 4 pontos, primeiro em `15:10:16Z`, após o DaemonSet ficar pronto |

Complementos:

- `count:garage_flow.http_server_requests_seconds{service:garage-flow,env:homologacao}` apresentou ponto em `15:10Z` após o tráfego de retorno.
- Consulta de logs por `service:garage-flow env:homologacao @correlationId:obs-telemetry-return-*` retornou **5 logs**, um para cada ID controlado, com `version=obs-validation-20261203`.

### Interpretação

- A ausência de telemetria foi detectável pela falta de novos pontos nas métricas essenciais durante a janela em que o node Agent estava removido.
- O retorno foi observado aproximadamente dois segundos após o DaemonSet reportar pronto (`15:10:14Z` → primeiro ponto `15:10:16Z`) e confirmado por logs/métricas de aplicação.
- Este teste valida o comportamento de ausência/retorno de coleta, mas **não** valida o disparo do monitor correspondente, porque T038 ainda está bloqueado pela ausência de application key/canal de escrita Datadog.

---

## Aplicação controlada em Datadog — percentis, dashboards e monitores (2026-12-04)

**Autorização/escopo**: o responsável forneceu uma application key fora do chat, salva localmente fora do repositório. O valor não foi impresso, commitado nem copiado para artefatos. A API key existente no cofre AWS foi lida sem exposição. Todas as escritas foram restritas a recursos com prefixo `Garage Flow —` ou às duas métricas `garage_flow.*`; nenhum recurso DossiVerde foi alterado.

### Percentile aggregations

- `garage_flow.http_server_requests_seconds`: tag configuration criada com `metric_type=distribution`, `include_percentiles=true` e tags controladas `env/exception/method/outcome/project/service/status/uri/version`.
- `garage_flow.service_order_status_duration_seconds`: tag configuration criada com `metric_type=distribution`, `include_percentiles=true` e tags controladas `env/project/service/status/version`.
- As consultas `p50:`/`p95:` deixaram de retornar `missing_aggregation`. Em compensação, até `2026-12-04T15:42Z` ainda retornavam 0 séries, enquanto `avg:`/`max:`/`count:` da mesma distribuição retornavam dados do tráfego novo. Isso indica ativação sintática/configuração criada, mas a formação dos percentis ainda estava pendente de propagação ou de uma limitação da conversão de buckets Prometheus; reconsultar antes de declarar os widgets p50/p95 plenamente validados.

### Dashboards aplicados

As definições versionadas precisaram de três correções de compatibilidade com a API atual antes de aplicar:

1. remover `is_read_only`, atributo descontinuado;
2. remover tags arbitrárias do metadata do dashboard porque a API atual restringe esse campo; a segregação continua pelo prefixo `Garage Flow —` e pelas tags nas consultas;
3. remover `live_span` dos widgets timeseries, propriedade não aceita pelo schema atual.

Recursos criados:

| Dashboard | ID Datadog | Resultado |
| --- | --- | --- |
| `Garage Flow — Operação` | `4i5-cy6-etf` | criado com status 200 |
| `Garage Flow — Ordens de serviço` | `ixm-ed8-7th` | criado com status 200 |

Consultas centrais já haviam sido validadas por API/MCP para logs, traces, métricas customizadas, CPU/memória e HPA. Percentis seguem com a ressalva acima.

### Monitores validados e aplicados

Todos os nove payloads de `observability/datadog/monitors.json` passaram por `POST /api/v1/monitor/validate` com status 200 antes da aplicação. Isso validou inclusive a sintaxe `percentile(last_15m):p95:` como evaluation aggregation de monitor.

| Monitor | ID | Estado inicial observado |
| --- | ---: | --- |
| falha crítica de notificação por lease expirado | 351407014 | No Data |
| falhas repetidas de entrega de notificação | 351407017 | No Data |
| taxa elevada de erros HTTP 5xx | 351407019 | OK |
| latência p95 elevada em endpoints críticos | 351407042 | No Data |
| saturação de CPU do workload | 351407048 | OK |
| saturação de memória do workload | 351407050 | Alert |
| reinicializações anormais de pods | 351407052 | OK |
| ausência de telemetria essencial da aplicação | 351407056 | OK |
| crescimento de erros de integração externa | 351407058 | No Data |

O estado `Alert` de memória é uma detecção real do workload local com requests pequenos; como ainda não há destinatário configurado, ele não notificou ninguém. Os monitores foram aplicados sem canal/destinatário porque o responsável ainda não escolheu o canal Garage Flow. Portanto T038 **não** pode ser marcada como concluída até configurar esse canal fora do repositório e revisar o estado final.

### Canal de notificação configurado

Em `2026-12-04`, após escolha explícita do responsável, os nove monitores `Garage Flow —` foram atualizados com um único destinatário de e-mail fornecido por ele. O endereço não foi escrito no repositório. Todos os PUTs retornaram status 200 e o handle ficou presente nos monitores. Como o monitor de memória já estava em `Alert` antes da configuração, uma notificação pode ser gerada conforme a avaliação/renotificação do Datadog; isso deve ser interpretado como alerta real do workload local, não como falha controlada T039.

Reconsulta de percentis em `15:47Z`: `p50`/`p95` continuavam sem séries apesar de `includePercentiles=true` e de `avg/max/count` terem dados. A hipótese pendente é atraso de propagação ou limitação da conversão de buckets; não declarar widgets percentis preenchidos até reconsulta posterior.
