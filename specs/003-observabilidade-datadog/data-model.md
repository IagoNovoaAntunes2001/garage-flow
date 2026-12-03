# Modelo de dados de telemetria: Observabilidade Datadog da fase 3

**Data**: 2026-12-03
**Especificação**: [spec.md](spec.md)

Este modelo descreve dados operacionais e contratos de telemetria. Ele não propõe novas tabelas de negócio nem altera o modelo de OS da fase 2.

## Identidade operacional

| Campo | Tipo | Obrigatório | Regra |
| --- | --- | --- | --- |
| `service` | texto | sim | valor fixo `garage-flow` |
| `env` | texto | sim | um de `local`, `ci`, `homologacao`, `producao`; nunca misturar validação com produção |
| `version` | texto | sim | commit, tag de imagem ou versão de release; não usar `latest` como versão final |
| `correlationId` | texto | sim em requisições HTTP | padrão `^[A-Za-z0-9._-]{1,100}$`; propagar de `X-Correlation-ID` ou gerar |
| `trace_id`/`dd.trace_id` | texto | quando trace existir | identificador técnico do trace; não substitui `correlationId` |
| `span_id`/`dd.span_id` | texto | quando trace existir | identificador técnico do span |
| `orderId` | UUID textual | opcional em logs/traces | permitido para investigação; proibido como dimensão de métrica |

## Eventos de log permitidos

Campos permitidos: timestamp, nível, logger, thread, mensagem, `correlationId`, identificadores de trace, tipo de evento técnico, status HTTP, método, rota sanitizada, duração, tipo de erro, ID técnico de OS/notificação, estado inicial/final de OS e resultado técnico.

Campos proibidos: senha, hash de senha, token JWT/tracking/integration, segredos, documento completo, payload de autenticação, payload completo de requisição/resposta, e-mail/telefone/endereço quando não necessário ao diagnóstico, dados de cartão ou cobrança e variáveis de ambiente.

Regras:

- Logs de HTTP usam rota sanitizada e não query string com dados pessoais.
- Logs de erro preservam classe/tipo e mensagem operacional segura, sem dados sensíveis.
- Eventos assíncronos precisam manter ID técnico da notificação/OS e, quando houver, correlação da transição de origem.
- Ausência de trace por amostragem não altera a obrigatoriedade do `correlationId` no log.

## Métricas técnicas permitidas

A lista exata coletada no Datadog deve ser limitada no check OpenMetrics. Métricas de alto volume ou labels não controlados ficam fora do MVP.

### Métricas da plataforma Spring/JVM

- Requisições HTTP: contagem, duração e status expostos pelo Actuator/Micrometer, especialmente `http_server_requests_seconds` ou equivalente.
- Recursos do processo/JVM: CPU, memória, threads, GC e uptime apenas se necessários aos dashboards.
- Saúde/readiness: usada por probes e verificação operacional, não como métrica pública externa.

### Métricas customizadas de negócio

| Nome lógico Prometheus | Tipo | Dimensões permitidas | Significado |
| --- | --- | --- | --- |
| `garage_flow_service_orders_total` | counter | nenhuma ou `result` controlado | OS criadas com sucesso |
| `garage_flow_service_order_status_transitions_total` | counter | `from_status`, `to_status` | transições confirmadas de OS; ambos os valores pertencem ao enum de status |
| `garage_flow_service_order_status_duration_seconds` | timer/histogram | `status` | duração agregada em `IN_DIAGNOSIS`, `IN_EXECUTION`, `FINISHED` e demais estados quando útil |
| `garage_flow_service_order_external_decisions_total` | counter | `decision`, `result` | decisões externas de orçamento processadas, duplicadas ou rejeitadas |
| `garage_flow_status_notifications_sent_total` | counter | nenhuma | notificações enviadas pelo adaptador externo |
| `garage_flow_status_notifications_failed_total` | counter | `error_type` | falhas de notificação classificadas em `recipient_missing`, `delivery_failed`, `lease_expired`, `unknown` |
| `garage_flow_integration_errors_total` | counter | `integration`, `error_type` | falhas de integrações críticas com categorias controladas |

Nota: `garage_flow_service_orders_total` é o nome efetivo porque `_created` é reservado pelo modelo
Prometheus/OpenMetrics; o sufixo `_created` não deve ser reintroduzido no nome base.

Regras de cardinalidade:

- Nunca usar `orderId`, `notificationId`, `correlationId`, documento, placa, e-mail, usuário ou IP como label de métrica.
- Labels de erro precisam ser enumerações internas controladas, não mensagens ou classes arbitrárias.
- Métricas de negócio são agregadas operacionais e não substituem consultas administrativas nem relatórios de domínio.

## Eventos e métricas de plataforma

| Área | Sinais mínimos | Finalidade |
| --- | --- | --- |
| Kubernetes workload | CPU/memória usada e solicitada, réplicas desejadas/disponíveis, restarts, estado Ready, falhas de probe | saúde e capacidade da aplicação |
| Kubernetes nodes/cluster | pressão de CPU/memória, nodes prontos, eventos de scale-up/down | distinguir aplicação de capacidade de cluster |
| RDS PostgreSQL | CPU, memória/armazenamento disponível, conexões, latência/throughput quando disponível | detectar gargalo do banco |
| API Gateway | contagem de requisições, 4xx/5xx, latência quando disponível | comparar borda com aplicação |
| Lambda authorizer | invocations, errors, duration, throttles quando disponível | avaliar autenticação na borda |

Quando uma métrica AWS não estiver disponível no MVP, a pendência precisa ser documentada com motivo, permissão faltante e caminho de habilitação.

## Resumo do ciclo de OS

O cálculo operacional usa eventos já persistidos em `service_order_status_history`:

- uma entrada de status representada por `from_status`, `to_status` e `occurred_at`;
- duração em um status é a diferença entre a entrada nesse status e a próxima transição confirmada;
- transições inválidas ou rejeitadas não geram evento de duração;
- reprocessamentos/idempotência não devem duplicar contadores;
- métricas são registradas somente após persistência confirmada da operação.

## Estados e classificações controladas

### Status de OS

Valores existentes: `RECEIVED`, `IN_DIAGNOSIS`, `AWAITING_APPROVAL`, `IN_EXECUTION`, `FINISHED`, `DELIVERED`.

### Resultados de decisão externa

Valores iniciais: `accepted`, `duplicate`, `rejected_invalid`, `rejected_stale`, `rejected_conflict`, `unauthorized`.

### Categorias de erro de integração/processamento

Valores iniciais: `recipient_missing`, `delivery_failed`, `lease_expired`, `validation_failed`, `conflict`, `unauthorized`, `unknown`.

Novos valores exigem revisão porque afetam cardinalidade, dashboards e alertas.
