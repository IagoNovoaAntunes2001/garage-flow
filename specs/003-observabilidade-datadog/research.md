# Pesquisa e decisões: Observabilidade Datadog da fase 3

**Data**: 2026-12-03
**Especificação**: [spec.md](spec.md)

## Inventário do estado atual

Evidências verificadas no repositório antes do desenho:

- `src/main/kotlin/com/example/techchallenge/shared/infrastructure/observability/CorrelationIdFilter.kt` já gera/propaga `X-Correlation-ID`, coloca o valor no MDC durante a cadeia, responde o cabeçalho e registra `http_request` com método, caminho sanitizado, status e duração. Há uma lacuna importante: o filtro remove o MDC antes de emitir esse log final, portanto a linha `http_request` atual pode não carregar `correlationId` mesmo com o cabeçalho correto. A saída também é texto simples, não JSON estruturado.
- `src/main/resources/application.properties` expõe somente `health` no Actuator e oculta detalhes. Não há endpoint Prometheus nem métricas operacionais publicadas.
- `build.gradle` contém Actuator, mas não contém registro Prometheus, OpenTelemetry, cliente Datadog ou dependência de tracing.
- `src/main/kotlin/com/example/techchallenge/serviceorder/application/ServiceOrderAuditLogger.kt` registra transições, decisões e consumo sem dados pessoais completos, mas esses eventos não viram métricas agregáveis.
- `src/main/kotlin/com/example/techchallenge/serviceorder/infrastructure/notification/StatusNotificationWorker.kt` registra falhas por ID técnico e tipo de erro, sem destinatário; esse fluxo precisa gerar indicador/alerta de falha de processamento.
- `src/main/kotlin/com/example/techchallenge/metrics/` já calcula tempo médio de execução por consulta administrativa, mas não exporta série temporal para observabilidade.
- `k8s/deployment.yaml` não possui etiquetas/anotações Datadog nem porta separada de management; probes usam `/actuator/health/*` na porta HTTP principal.
- `k8s/hpa.yaml` usa CPU/memória do metrics-server. Isso atende escala automática, mas não fornece visibilidade histórica no Datadog.
- `infra/main.tf` provisiona EKS e RDS; `infra/gateway.tf` provisiona API Gateway, NLB interno e Lambda authorizer. Não há integração Datadog/AWS nem forwarder/DBM.
- `.github/workflows/ci.yml` usa Helm para componentes de cluster, mas a permissão de deploy da aplicação é administrativa apenas no namespace `default`. O Datadog Agent é componente cluster-wide e exigirá autorização/permissão deliberada.
- Consulta MCP Datadog em 2026-12-03 conectou com sucesso e encontrou três dashboards existentes (`DossiVerde — Operação`, `DossiVerde — Jornada documental`, `DossiVerde — Funil comercial`). Buscas por métricas `garage`, `tech-challenge`, `serviceorder`, `service_order` e `jvm` não retornaram resultados nas últimas 24 horas. Ou seja, a conta configurada não evidencia telemetria do Garage Flow.

## Enunciado oficial e recorte de escopo

O enunciado oficial `13SOAT - Fase 3 - Tech Challenge` foi localizado e revisado em 2026-12-03. Ele confirma que observabilidade é apenas uma das frentes da fase. Para esta feature, o recorte obrigatório é:

| Requisito oficial | Tratamento nesta feature |
| --- | --- |
| Integrar ferramenta como Datadog ou New Relic | Datadog foi escolhido pelo usuário |
| Monitorar latência das APIs | FR-005, dashboard operacional e alerta de latência |
| Monitorar CPU/memória do Kubernetes | FR-007 e dashboard operacional |
| Monitorar healthchecks e uptime | FR-007, FR-015 e alertas de indisponibilidade/ausência de telemetria |
| Alertar falhas no processamento de ordens de serviço | FR-006, FR-017 e contrato de alertas |
| Logs estruturados em JSON com correlação entre requisições | FR-001, FR-002 e contrato de logs |
| Dashboard com volume diário de OS | FR-016 |
| Dashboard com tempo médio por status Diagnóstico, Execução e Finalização | FR-016 e modelo `service_order_status_duration_seconds` |
| Dashboard com erros/falhas nas integrações | FR-016, métricas de integração e contrato de dashboards |
| Vídeo demonstrando dashboard, logs e traces em execução | US5 e evidências; a gravação/publicação do vídeo não faz parte desta feature |

O enunciado também exige itens fora do recorte desta feature: autenticação por CPF com function serverless e JWT, segregação em quatro repositórios com CI/CD, proteção de branches e deploys de homologação/produção, documentação arquitetural completa com diagramas/RFCs/ADRs/ER, READMEs dos quatro repositórios, vídeo de até 15 minutos e PDF final no portal com confirmação do usuário `soat-architecture`. Esses itens devem entrar em um planejamento da fase 3 completa; não serão implementados implicitamente nesta feature de observabilidade.

## Decisões

### 1. Escopo desta feature

**Decisão**: tratar esta feature como a fatia de observabilidade/Datadog da fase 3, não como a fase 3 completa.

**Rationale**: o usuário escolheu explicitamente “Datadog e observabilidade” como escopo. O enunciado oficial confirmou que a fase completa também exige requisitos corporativos adicionais — quatro repositórios, autenticação CPF serverless e separação de infraestrutura — que precisam de planejamento e decisão próprios.

**Alternativas consideradas**: tentar cobrir a fase 3 completa nesta feature foi rejeitado porque misturaria segurança/arquitetura/documentação com observabilidade e aumentaria demais o risco da entrega. Usar o dossiê DossiVerde como fonte foi descartado porque o domínio correto é Garage Flow.

### 2. Conta e organização Datadog

**Decisão**: usar inicialmente a organização Datadog `dossiverde` para a validação acadêmica, conforme preferência do usuário, mas somente com segregação por tags e guardrails de custo documentados em `docs/operations/datadog-account.md`. A decisão será reavaliada antes do fim do trial ou ao primeiro sinal de custo.

**Rationale**: a organização já está conectada por MCP e o usuário prefere reutilizá-la se não houver custo. O UUID da organização sugere criação recente e possível trial ativo, mas isso não é garantia de custo zero permanente. A documentação oficial indica trial de 14 dias; depois dele, o Free tier de infraestrutura não cobre todos os produtos necessários — especialmente APM/traces, logs e recursos de containers/Kubernetes.

**Alternativas consideradas**: criar uma organização dedicada ao Garage Flow foi preterido temporariamente pela preferência do usuário, mas continua sendo fallback recomendado se houver custo, contaminação ou necessidade de operação contínua. Criar recursos pela sessão MCP atual não é suficiente porque o acesso MCP informado é somente leitura.

### 3. Coleta em Kubernetes

**Decisão**: usar Datadog Agent/Cluster Agent no EKS, instalado por Helm em namespace dedicado `datadog`, com credenciais em segredo externo e configuração versionada em `k8s/datadog/`.

**Rationale**: o projeto já usa Kubernetes e Helm para componentes operacionais. O Agent coleta métricas/eventos/logs do cluster e recebe traces. Documentação oficial: [Amazon EKS](https://docs.datadoghq.com/integrations/amazon-eks.md), [log collection](https://docs.datadoghq.com/containers/kubernetes/log.md) e [APM no Kubernetes](https://docs.datadoghq.com/containers/kubernetes/apm.md).

**Alternativas consideradas**: Datadog Operator/EKS add-on é viável, mas adiciona outro modelo de instalação e restrições próprias; Helm é mais consistente com o workflow atual. Coleta somente por CloudWatch foi rejeitada porque não cobre logs/traces da aplicação nem métricas customizadas com a granularidade necessária.

### 4. Instrumentação de traces Java

**Decisão**: usar injeção do Java tracer pelo Admission Controller com unified service tags e versão da biblioteca fixada/revisada, habilitando `DD_LOGS_INJECTION` ou comportamento equivalente. Configurar explicitamente somente o cabeçalho seguro `x-correlation-id` como tag de trace, usando `DD_TRACE_HEADER_TAGS` ou equivalente, para permitir busca pelo mesmo identificador; não habilitar tagging indiscriminado de headers porque cookies, Authorization e tokens são sensíveis.

**Rationale**: evita embutir o agente Java na imagem da aplicação e permite rollout controlado no pod. Documentação oficial: [injeção local por Admission Controller](https://docs.datadoghq.com/tracing/guide/local_sdk_injection.md) e [tutorial Java](https://docs.datadoghq.com/tracing/guide/tutorial-enable-java-admission-controller.md).

**Alternativas consideradas**: embutir `dd-java-agent` na imagem aumenta superfície de vulnerabilidades e acopla release da aplicação à biblioteca. Single Step Instrumentation cluster-wide foi considerada ampla demais para o primeiro incremento. OpenTelemetry puro foi considerado, mas o requisito é demonstrar Datadog e o tracer nativo reduz complexidade de correlação.

### 5. Métricas da aplicação

**Decisão**: publicar métricas via endpoint Actuator/Prometheus e coletá-las pelo Datadog Agent com OpenMetrics Autodiscovery, restringindo a lista de métricas coletadas.

**Rationale**: Spring Boot/Micrometer já é a base natural da aplicação; o endpoint Prometheus é independente de credenciais Datadog na aplicação. O Agent faz scraping interno. Documentação oficial: [Kubernetes Prometheus/OpenMetrics](https://docs.datadoghq.com/containers/kubernetes/prometheus.md). A configuração deve limitar métricas porque, por padrão, métricas coletadas pelo check genérico são consideradas custom metrics e podem gerar custo/cardinalidade.

**Alternativas consideradas**: enviar métricas diretamente por API Datadog exige chave no processo da aplicação e amplia impacto de indisponibilidade. DogStatsD é viável, mas introduz cliente/configuração adicional antes de provar necessidade. CloudWatch não cobre métricas customizadas de negócio com o mesmo fluxo operacional.

**Registro de implementação (2026-12-03)**: `io.micrometer:micrometer-registry-prometheus` foi adicionada sem versão explícita no `build.gradle`, propositalmente herdando `1.16.8` do BOM do Spring Boot 4.0.9 (confirmado por `./gradlew dependencies --configuration runtimeClasspath`). O motivo é expor scraping Prometheus independente de credenciais Datadog, mantendo a versão alinhada ao Micrometer gerenciado pelo framework. Qualquer override manual de versão deve ser justificado aqui ou em ADR. Na validação local, o nome efetivo da métrica de criação passou a ser `garage_flow_service_orders_total`: o sufixo `_created` é reservado pelo modelo Prometheus/OpenMetrics e não pode ser reintroduzido no nome base sem sanitização pelo client.

### 6. Logs estruturados

**Decisão**: escrever logs de console em JSON estruturado usando o suporte do Spring Boot, formato `logstash`, mantendo stdout/stderr como fonte única no container.

**Rationale**: o Spring Boot 3.4+ suporta `logging.structured.format.console=logstash`, e o formato inclui pares do MDC no JSON. Isso cobre o `correlationId` já existente e facilita ingestão sem parsers frágeis. Documentação oficial: [Spring Boot Logging](https://docs.spring.io/spring-boot/reference/features/logging.html). A correlação Datadog recomenda logs JSON e injeção de identificadores de trace: [Correlating Java Logs and Traces](https://docs.datadoghq.com/tracing/other_telemetry/connect_logs_and_traces/java.md).

**Alternativas consideradas**: manter texto simples exigiria parsing multilinha e regras frágeis. Escrever arquivos de log dentro do container contraria o modelo recomendado de logs de container em stdout/stderr. Formato ECS também funcionaria; `logstash` foi escolhido por compatibilidade com exemplos Datadog/Java e por preservar MDC de forma simples.

### 7. Exposição do endpoint de métricas

**Decisão**: isolar endpoints operacionais em porta interna de management, sem publicá-los pelo caminho público do API Gateway. O desenho inicial prevê porta de management dedicada no pod e ajuste de probes/service/health check após validação.

**Rationale**: `infra/gateway.tf` tem rota `$default` em proxy para a aplicação. Expor `/actuator/prometheus` na porta principal poderia tornar métricas acessíveis externamente se alguma regra de segurança falhar. Porta separada reduz esse risco e permite scraping interno pelo Agent.

**Alternativas consideradas**: proteger o endpoint na mesma porta por IP ou cabeçalho é frágil atrás de NLB/API Gateway. Não expor métricas inviabiliza a coleta. Abrir detalhes do Actuator foi rejeitado por segurança.

### 8. Métricas de negócio

**Decisão**: criar uma porta de telemetria na camada de aplicação e implementação na infraestrutura, registrando contadores/timers de baixa cardinalidade após operações confirmadas. Métricas iniciais: criação de OS, transições por situação, duração agregada por etapa, decisões externas e falhas de notificação/integração.

**Rationale**: preserva o domínio independente de framework e evita alta cardinalidade. O histórico de status já contém informação suficiente para calcular durações por etapa no ponto de transição.

**Alternativas consideradas**: consultar o banco continuamente para dashboards foi rejeitado porque mistura fonte analítica com operação e aumenta carga. Colocar Micrometer diretamente no domínio violaria a independência do domínio. Usar IDs de OS como tag foi rejeitado por cardinalidade.

### 9. AWS, RDS, API Gateway e Lambda

**Decisão**: no MVP, habilitar/documentar integração AWS padrão para métricas de RDS, API Gateway e Lambda quando autorizado. Database Monitoring, logs de API Gateway por forwarder e tracing serverless ficam como incremento posterior se o enunciado ou a demonstração exigir.

**Rationale**: a integração padrão AWS/RDS já fornece métricas de infraestrutura com menor complexidade. Documentação: [Amazon RDS](https://docs.datadoghq.com/integrations/amazon-rds.md), [API Gateway](https://docs.datadoghq.com/integrations/amazon-api-gateway.md), [Lambda logs](https://docs.datadoghq.com/serverless/aws_lambda/logs.md). DBM exige permissões, parametrização e possível custo adicional.

**Alternativas consideradas**: DBM completo foi adiado por credenciais, custo e escopo. Não observar AWS foi rejeitado porque a fase 2 depende desses recursos para demonstração.

### 10. Dashboards e alertas reproduzíveis

**Decisão**: versionar definições ou exportações dos dashboards/monitores em `observability/datadog/` e documentar o processo de aplicação. Aplicar mudanças somente após autorização e com credenciais externas. Se a automação por API/Terraform não estiver pronta, a criação manual fica bloqueada em evidência/pendência, não tratada como configuração reproduzível concluída.

**Rationale**: dashboards criados só na UI são difíceis de revisar e reproduzir. A sessão MCP atual é somente leitura e não deve ser tratada como canal de escrita.

**Alternativas consideradas**: Terraform Datadog é adequado, mas introduz provider, estado e chaves adicionais; será avaliado na implementação. Criação manual sem exportação foi rejeitada como entrega final por não ser reproduzível.

### 11. Privacidade e cardinalidade

**Decisão**: estabelecer lista explícita de campos permitidos e proibidos antes da implementação. IDs de OS podem aparecer em logs/traces para investigação, mas não como dimensões de métricas. Documentos, tokens, senhas, segredos, payloads e dados de autenticação são proibidos.

**Rationale**: a constituição exige que logs e telemetria não exponham dados sensíveis. Métricas de alta cardinalidade também aumentam custo e ruído.

**Alternativas consideradas**: mascarar somente documentos foi considerado insuficiente, pois tokens e payload de autenticação também são sensíveis. Remover todos os IDs técnicos impediria investigação; por isso IDs de OS/correlação permanecem em logs/traces com controle.

## Pendências de decisão operacional

Não bloqueiam o desenho, mas bloqueiam execução real:

1. Confirmar se o recorte de observabilidade será entregue antes das demais frentes da fase 3 ou integrado a um plano maior; o enunciado oficial já foi revisado e não exige DBM, serverless tracing ou forwarder especificamente.
2. Confirmar se será criada conta Datadog nova ou se a organização atual poderá ser usada com segregação autorizada.
3. Confirmar região/site Datadog e canal de alerta (e-mail, Slack ou outro).
4. Autorizar instalação cluster-wide do Agent no EKS e eventual integração AWS/Datadog.
5. Definir versão exata e revisada da imagem/biblioteca Java do Datadog no momento da implementação, evitando `latest`.

## Decisões e evidências posteriores (2026-12-04)

As pendências acima registram o desenho inicial; o estado operacional atual e os horários estão em `docs/operations/observability-validation.md`.

- A validação Kubernetes foi executada em kind local porque o projeto AWS original foi removido por custo. O ambiente atual não tem EKS/RDS/API Gateway/Lambda para demonstrar; a integração AWS-Datadog segue fora do MVP e requer infraestrutura/autorização específicas. Nenhuma evidência kind substitui validação futura em EKS.
- A organização Datadog compartilhada foi escolhida e autorizada com prefixo `Garage Flow —` e tags `project/service/env/version`; Agent/Cluster Agent e tracer Java de versão fixada foram validados. Os dois dashboards e nove monitores foram aplicados; o canal foi configurado fora do repositório.
- Para as distribuições derivadas de buckets OpenMetrics, `includePercentiles=true` foi ativado somente em `garage_flow.http_server_requests_seconds` e `garage_flow.service_order_status_duration_seconds`. As consultas `p50/p95` passaram a ter séries depois de tráfego novo e transições fictícias; não inferir ausência permanente a partir de pontos anteriores à ativação.
- Datadog normaliza valores das tags de status de OS para minúsculas (`in_diagnosis`); os enums no domínio continuam maiúsculos. O filtro versionado do dashboard de OS foi corrigido para as tags observadas, mas o dashboard remoto ainda está com o filtro antigo. Não houve atualização remota nesta correção.
- O worker de notificações está desativado na validação kind. T039 foi executada parcialmente: o fluxo local falhou e recuperou, o monitor correto disparou, mas os monitores não voltaram a `OK` porque os contadores OpenMetrics de falha são esparsos e param de reportar; sem pontos na janela, a avaliação é ignorada e o estado anterior é preservado. As queries versionadas de contagem absoluta foram corrigidas com `default_zero`, mas essa correção ainda depende de aplicação remota autorizada e revalidação. Não aplicar essa mesma função automaticamente à taxa 5xx, que envolve divisão de contadores e tem semântica diferente.
