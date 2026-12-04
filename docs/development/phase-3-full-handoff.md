# Handoff — fase 3 completa do Garage Flow

**Data**: 2026-12-04 (T033/T039/T049 concluídas; restam T045/T051; encerrar esta sessão por contexto)
**Workspace correto**: `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow`
**Branch atual**: `feature/fase3-observabilidade-datadog`
**Origem**: clone de `https://github.com/IagoNovoaAntunes2001/garage-flow.git`

> ## GUARDRAIL DE CONTEXTO (instrução permanente do responsável)
> Se a sessão consumir contexto demais, PARE o trabalho em estado estável, atualize este
> handoff com o estado exato e prossiga em nova sessão. Nunca continue operando com
> contexto degradado. O responsável deve ser avisado antes da troca de sessão.

## Estado atual — LEIA PRIMEIRO (reconsulta 2026-12-04)

**Fase**: T029, T033, T034, T038–T040, T044, T046–T050 concluídas; T045 e T051 pendentes. A validação T029 ocorreu em kind local, não em EKS real. Os artefatos anteriores foram publicados em `49b5909`; as mudanças desta rodada ainda não foram commitadas. Antes de qualquer nova alteração, confirmar `git status --short --branch` e `git log --oneline -3`. Não apagar, não resetar e não usar `git clean` em trabalho alheio.

### Sessão 8 — T039 diagnosticada e T049 concluída (2026-12-04, até ~18:05Z)

- Reconsulta somente leitura Datadog entre `17:13–17:36Z`: monitor de entrega `351407017` seguia `Warn`; monitor de integração `351407058` seguia `Alert`. Não houve `[Recovered]` deles desde `16:10Z`. O `[Re-Triggered]` de integração em `17:14:18Z` é renotificação horária do estado `Alert`, não nova falha. O estado remoto ainda tinha as queries antigas, sem `default_zero`.
- Causa identificada e documentada: os contadores OpenMetrics de falha são esparsos e param de reportar quando a causa é corrigida. Sem pontos na janela, a avaliação do monitor é `skipped`; como o monitor é stateful, preserva `Alert`/`Warn`. Consulta exploratória com `default_zero(sum:...as_count())` retornou zeros contínuos após a recuperação e preservou os pontos da falha. Para contagem absoluta isso é a correção local adequada; não aplicar automaticamente à taxa 5xx com divisão.
- Correção **somente local/versionada** em `observability/datadog/monitors.json`: `default_zero` adicionado às queries de `lease_expired`, `delivery_failed` e erros de integração. Monitores remotos **não foram alterados**. T039 só pode fechar após PUT autorizado nesses monitores, observação de `[Recovered]`/`OK` ou documentação de nova limitação comprovada.
- T049 executada com sucesso sem parar/usar containers legados: projeto Docker isolado `garageflow-t049`, portas host alternativas `18080/18081/15432/18025`, fluxo fictício OS até `AWAITING_APPROVAL`, correlação preservada, Prometheus `200` somente em management e `404` na pública, métricas esperadas presentes, scans de privacidade sem documento/senha/JWT/tracking token em logs e sem IDs/correlation/documento/tracking/senha em métricas. Projeto, containers, rede, volume e arquivo temporário criados para o teste foram removidos; containers `tech-challenge-*` seguem rodando.
- Validações locais após as edições: parse JSON dos monitores/dashboard de OS ✅, `scripts/validate-k8s-observability.sh` ✅ 68 verificações, `git diff --check` ✅. Working tree tinha 10 arquivos modificados, sem commit/push.
- Nenhuma mutação AWS/Kubernetes/Datadog foi feita nesta sessão. AWS MCP falhou ao listar ferramentas; `~/.garage-flow-datadog.env` contém somente `DD_APP_KEY` (não imprimir), então ainda falta viabilizar `DD_API_KEY` com segurança para o PUT já autorizado no dashboard `ixm-ed8-7th` e para os PUTs de monitor ainda não autorizados. Não usar AWS CLI no shell nem `aws login` sem confirmação. Cluster kind e sink `mailpit-t039` continuam preservados; não remover sem confirmação.
- O responsável confirmou que o e-mail de alerta de T039 chegou à caixa configurada no domínio/provedor DossiVerde; não versionar o endereço. Ele autorizou explicitamente PUTs restritos nos monitores `351407014`, `351407017` e `351407058` para adotar somente as queries com `default_zero`, preservando canal/mensagem/tags/thresholds, e escolheu usar a sessão AWS existente para ler a API key sem imprimir segredos. Um script descartável `/tmp/garageflow_dd_reconcile.py` foi preparado com snapshot+diff restrito+validate+PUT+releitura; **ainda não executado** porque `aws login` no perfil default ficou aguardando retorno do navegador. Se a sessão trocar, recomeçar pela confirmação do login e não assumir que o PUT ocorreu.
- Login AWS default renovado com sucesso. O script `/tmp/garageflow_dd_reconcile.py` executou snapshot+preflight+validate+PUTs autorizados: monitores `351407014`, `351407017` e `351407058` agora têm queries remotas com `default_zero`; dashboard `ixm-ed8-7th` agora tem as duas queries de duração com status minúsculos. Snapshot fora do repositório teve hash `5097b2279406b1ee0efc0e5d011b251a1655e10a3e820b3db5bb0b14cac10928` e foi descartado. Estados imediatos após PUT: `No Data`, `Warn`, `Alert`; é obrigatório aguardar/reconsultar avaliações e eventos antes de fechar T039. T033 pode ser fechada somente após registrar essa confirmação de queries remotas.
- Reconsulta posterior concluiu T039: `351407014`, `351407017` e `351407058` ficaram `OK` com modificação avaliada em `18:27:51–18:27:53Z`; eventos `[Recovered]` foram confirmados para integração em `18:27:18Z` e entrega em `18:27:37Z`. T033 também foi marcada concluída porque o dashboard remoto foi reconciliado/revalidado. Restam somente T045 e T051. Script, snapshot e venv temporários em `/tmp` foram removidos; nenhum segredo foi impresso ou persistido no repositório. **Encerrar esta sessão por contexto alto após commit/validação estável e retomar T045/T051 em nova sessão.**

### Estado mais recente após T039 parcial (2026-12-04, 16:28Z)

- O responsável autorizou por escolha explícita **ambas** as ações: PUT restrito no dashboard de OS `ixm-ed8-7th` após snapshot e T039 no kind com alerta que poderia enviar e-mail real. O dashboard remoto **não foi atualizado**: Datadog MCP tem apenas leitura; aplicação key somente em `~/.garage-flow-datadog.env`, API key somente no cofre AWS, Python local sem `boto3`. Não imprimir/transferir segredos, não executar AWS CLI no shell, não executar `aws login` sem confirmação se a sessão expirou.
- T039 **executada parcialmente** no kind: Mailpit `v1.27.8` carregado na imagem do nó via Docker/containerd (binário `kind` ausente) e Deployment/Service `mailpit-t039` criados somente no namespace `default`. Criada OS fictícia com endereço `.invalid`, três notificações `PENDING`. Worker habilitado com SMTP **127.0.0.1:1**, auth/TLS desativados, às `16:10:53Z`; nenhuma mensagem de negócio saiu para servidor externo. Monitor de entrega `351407017` disparou `Alert` e `lastNotifiedTs=16:13:37Z` (~2m44s desde o início); monitor de integração `351407058` também disparou às `16:14:18Z`. O Datadog pode ter enviado e-mail real ao destinatário configurado; a entrega externa NÃO está comprovada.
- Para preservar a fila, o worker foi pausado antes de esgotar tentativas; depois foi apontado ao sink **local** e reativado em `16:14:52Z`. As três notificações fictícias chegaram a `SENT` com 5 tentativas em `16:15:39Z` (~47s após recuperação do SMTP). O monitor de entrega caiu para `Warn` em `16:24:37Z`, porém seguia `Warn` às `16:28:40Z`; o de integração ainda estava `Alert`. Nenhum tinha `lastResolvedTs`. **T039 continua aberta** até observar/registrar recuperação do(s) monitor(es) ou uma limitação comprovada de ausência de dados.
- ConfigMap do workload foi restaurado em `16:27:49Z–16:28:47Z`: `NOTIFICATIONS_ENABLED=false`, sem `MAIL_HOST` no ConfigMap, `MAIL_PORT=587`, `MAIL_SMTP_AUTH=true`, `MAIL_SMTP_STARTTLS=true`; dois backends `1/1 Running`, as três notificações `SENT`. O sink `mailpit-t039` continua `1/1 Running` **sem uso pelo backend** para preservar evidências; não apagar sem confirmação explícita. O rollout acrescentou uma anotação `restartedAt` ao Deployment, sem alterar o manifesto versionado. Não foi criado/removido recurso AWS nem tocado DossiVerde/clone antigo.
- O handoff, evidência operacional e resumo da submissão registram horários e limites; alterações locais seguem **sem commit/push**. Próximo passo seguro: reconsultar em leitura os monitores `351407017`/`351407058` e o evento de recuperação; verificar, com o responsável, se o e-mail de T039 chegou. Só então decidir sobre concluir T039 ou documentar lacuna real de `No Data`/recuperação. Separadamente, viabilizar de modo seguro as credenciais para o PUT já autorizado **somente** no dashboard `ixm-ed8-7th` e revalidar suas duas queries. T045/T049/T051 seguem abertas; Docker local conflita com portas ocupadas pelo clone legado (não parar).

### Pausa operacional após aprovação específica (2026-12-04, ~16:10Z) — histórico anterior à T039

- O responsável autorizou expressamente **ambas** as ações: (1) snapshot por leitura e PUT restrito no dashboard `Garage Flow — Ordens de serviço` ID `ixm-ed8-7th`, corrigindo somente os filtros `avg/p95` de status e revalidando; (2) T039 no kind com SMTP isolado, três falhas fictícias, alerta no monitor `351407017` que **pode enviar e-mail real**, recuperação com sink SMTP local e retorno a `OK`. Não tocar recursos DossiVerde nem o clone antigo.
- **Naquele instante, nenhuma das ações tinha sido executada** (T039 ocorreu depois, como descrito acima). Um `GET` do dashboard remoto confirmou as duas queries antigas; o JSON local já tem a correção. A ferramenta MCP Datadog desta sessão é somente leitura. O arquivo `~/.garage-flow-datadog.env` contém apenas a chave de aplicação (não imprimir); a API key continua somente no cofre AWS. O Python local não possui `boto3`; não foi feito `aws login`, leitura do valor do segredo nem PUT no Datadog. Não usar AWS CLI no shell. Se a sessão AWS local expirar, solicitar confirmação antes de `aws login`.
- Preflight T039: `NOTIFICATIONS_ENABLED=false`, `MAIL_HOST` não definido no ConfigMap, fila local com `FAILED=10` e nenhum `PENDING`, dois backends `1/1 Running`, Agent e Cluster Agent saudáveis. A imagem Docker `axllent/mailpit:v1.27.8` existe localmente. A tentativa de `kind load docker-image` **não executou nenhuma carga**, pois o binário `kind` não está no PATH nem nos caminhos comuns inspecionados. Nenhum Pod/Service Mailpit foi criado e nenhuma configuração do cluster foi alterada. Antes de ligar o worker, garantir override de `MAIL_HOST`/porta para endpoint inválido **no próprio kind** (nunca SMTP externo), preparar sink local e confirmar o estado da fila. Depois de três falhas fictícias, observar alerta/e-mail, trocar para sink local, aguardar retries/recuperação, restaurar ConfigMap/deployment e registrar horários. Não usar o Mailpit do clone antigo.
- As mudanças da rodada permanecem em **8 arquivos modificados, sem commit/push**, incluindo o JSON corrigido, `spec.md`, `research.md`, `tasks.md` e documentos operacionais/handoff. `scripts/validate-k8s-observability.sh` passou com 68 verificações, JSONs parsearam e `git diff --check` passou. A branch segue `feature/fase3-observabilidade-datadog`, último HEAD `49b5909` sincronizado; `T033` reaberta, `T044/T046` marcadas concluídas, `T039/T045/T049/T051` abertas. O cluster kind deve permanecer em execução até decisão explícita do responsável.

### Complemento com tráfego novo (2026-12-04, até 16:04Z) — histórico da validação dos percentis

- No kind, `NOTIFICATIONS_ENABLED=false`, Agent `3/3 Running`, dois backends `1/1 Running`; 15 requests HTTP controlados retornaram `400` em `16:00:20Z`, sem credenciais. `p50/p95` HTTP passaram a ter séries e as queries por `uri` também. Uma OS fictícia sem e-mail foi criada e transicionada duas vezes (200); duração por status `RECEIVED` e `IN_DIAGNOSIS` passou a ter `p50/p95` em `16:02–16:03Z`. Houve uma falha local na extração do ID após criação `201`; a OS não foi recriada, o ID foi recuperado por listagem e o fluxo terminou com `AWAITING_APPROVAL`. Sem mutação Datadog/AWS, envio de e-mail ou alteração de configuração do cluster.
- **Achado:** a query do widget de duração do dashboard de OS usa `status IN (IN_DIAGNOSIS,IN_EXECUTION,FINISHED)`, mas as séries Datadog têm `status:in_diagnosis`. A query original retornou 0 séries; com valores em minúsculas retornou 1 série. Corrigidos `avg/p95` apenas no JSON versionado `observability/datadog/dashboard-ordens-servico.json`; **dashboard remoto `ixm-ed8-7th` continua desatualizado**, requer autorização específica para reconciliar. T033 foi reaberta por não satisfazer a validação das queries; monitor p95 `351407042` agora `OK`.
- Uma leitura do dashboard remoto confirmou às `16:05Z` que ele ainda contém **ambas** as queries `avg/p95` com filtro em maiúsculas, enquanto o JSON local já foi corrigido. `docs/operations/datadog-dashboards.md` foi atualizado para evitar reaplicação indiscriminada de ambos os painéis. T044 consolida evidências com lacunas explícitas; T046 registra divergências entre plano e execução no spec/research.
- O monitor de memória segue `Alert`, sem evento novo desde `15:39Z`; esse evento antecedeu a configuração do canal. T039 **não executada**. Worker desativado; fila local tinha 10 `FAILED`, 0 `PENDING` na leitura agregada. Para T039, isolar SMTP no kind, usar contatos fictícios e confirmar antes o disparo de alerta que pode gerar e-mail real. Preservar cluster local até confirmação de desativação.
- Evidência completa em `docs/operations/observability-validation.md`; resumo da apresentação em `docs/submission/observabilidade-fase-3.md`. Mudanças desta rodada ainda não foram commitadas/pushadas.
- T049 (Docker) continua pendente: portas `8080`, `5432` e `8025` estão ocupadas por containers legados `tech-challenge-*`, que não foram usados/parados; T045 (documentação final) e T051 (aceite final) também continuam abertas. Não remover o cluster kind sem confirmação explícita.

### Reconsulta somente leitura (2026-12-04, 15:54Z) — histórico anterior ao tráfego novo

- Branch `feature/fase3-observabilidade-datadog` estava limpa e sincronizada em `49b5909` antes desta anotação; não houve mutação Datadog, Kubernetes ou AWS nem falha controlada.
- Nas duas distribuições, `p50/p95` seguem com 0 séries, sem `missing_aggregation`. A configuração foi modificada em `15:37Z`; o último ponto HTTP observado foi `15:38:05Z` (quatro pontos de `avg/max/count` desde `15:35Z`), e duração de OS não teve ponto novo nessa janela. É preciso tráfego controlado posterior à propagação e novas transições de OS para diferenciar propagação de limitação de buckets/DDSketch. Não declarar percentis validados.
- Os nove monitores `Garage Flow —` estão publicados com canal presente: 4 `OK`, 4 `No Data` e memória em `Alert`. O único evento `source:alert project:garage-flow` desde `15:25Z` foi o de memória em `15:39:10Z`, antes da edição do canal em `15:46:48Z`; `lastNotifiedTs` também é `15:39:10Z`. Não há comprovação de envio/entrega de e-mail após configurar o canal, nem de T039.
- Evidência detalhada em `docs/operations/observability-validation.md`; resumo corrigido em `docs/submission/observabilidade-fase-3.md`. Próximo passo: revalidar percentis com dados novos e, separadamente, planejar T039 apenas no cluster local com registro de disparo, notificação efetiva, causa e recuperação. Não remover o cluster sem confirmação explícita.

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

---

## Sessão 9 — fechamento final da spec 003: T045/T051 concluídas (2026-12-04)

**Estado ao final da sessão, antes do commit final desta seção:** branch `feature/fase3-observabilidade-datadog`, todas as tarefas `T001`–`T051` da spec 003 marcadas concluídas; as alterações de documentação/validação ainda estavam no working tree aguardando commit/push final.

### O que esta sessão fez

- Confirmou branch/HEAD/working tree e fez push sem force dos dois commits que estavam pendentes: `97e07a8` e `bb2d5b1`.
- Concluiu T045 atualizando `README.md`, `docs/development/phase-3-datadog-handoff.md` e `infra/README.md` com permissões, custos, estado final validado e procedimento seguro de desativação.
- Executou T051 em modo somente leitura:
  - revalidou remotamente os dashboards `4i5-cy6-etf` e `ixm-ed8-7th`;
  - confirmou as queries minúsculas `in_diagnosis,in_execution,finished` no dashboard de OS;
  - revalidou os nove monitores `Garage Flow —` com `project:garage-flow` e canal externo não versionado;
  - confirmou `default_zero` e estado `OK` nos monitores esparsos `351407014`, `351407017` e `351407058`;
  - registrou que `351407050` (memória) estava `Warn` em `19:37Z` por uso real do workload kind, sem invalidar T039/T040.
- Corrigiu documentação de estado atual que ainda dizia que T038/T039/reconciliação estavam pendentes; seções históricas datadas em `observability-validation.md` foram preservadas como histórico.
- Atualizou `specs/003-observabilidade-datadog/checklists/requirements.md` com matriz final de US1–US5 e SC-001–SC-008, incluindo ressalvas aceitas/documentadas.
- Marcou T051 como concluída em `specs/003-observabilidade-datadog/tasks.md`.

### Verificações finais executadas nesta sessão

- Parse dos três JSONs Datadog: aprovado.
- `git diff --check`: aprovado.
- `scripts/validate-k8s-observability.sh`: aprovado com 68 verificações.
- Validação estática adicional de dashboards/monitores/privacidade/documentos obrigatórios: aprovada.
- Não houve alteração de código nesta sessão; as regressões Gradle anteriormente registradas permanecem a evidência aplicável: `./gradlew clean test` com 131 testes/0 falhas e `./gradlew build koverVerify` aprovado.

### Estado remoto Datadog final relevante

- Dashboards preservados para avaliação: `Garage Flow — Operação` (`4i5-cy6-etf`) e `Garage Flow — Ordens de serviço` (`ixm-ed8-7th`).
- Nove monitores `Garage Flow —` preservados; credenciais e destinatário externo não estão no repositório.
- A tag remota/versionada `notification-channel:pending-t038` é cosmética/histórica. Ela não indica canal ausente; alterá-la exigiria reconciliação remota separada e explicitamente autorizada.
- Nenhum recurso DossiVerde foi alterado.

### Ressalvas finais que não devem ser apagadas

- T029/T033/T039/T040 foram validados em **kind local** `garage-flow-obs`, não em EKS. Não apresentar como validação AWS/EKS.
- RDS, API Gateway, Lambda authorizer, Secrets Store CSI real e integração AWS-Datadog seguem sem validação porque a infraestrutura AWS original foi removida por custo.
- Não foi executado um teste dedicado de reinicialização de pod apenas para o cenário de restart; monitor/query foram validados, mas a falha específica não foi exercitada.
- O cluster kind `garage-flow-obs` e o sink `mailpit-t039` continuam preservados por escolha do responsável; não remover sem confirmação.
- Containers legados `tech-challenge-*` podem continuar rodando; não usar/parar/apagar sem autorização.
- Não criar infraestrutura AWS nem executar `aws login` sem autorização explícita.
- Para desativação futura, seguir `docs/development/phase-3-datadog-handoff.md`: revisar recursos individualmente, preferir preservar dashboards/monitores durante avaliação, não tocar em DossiVerde e revogar somente chaves dedicadas depois do fim da coleta.

### Próximo passo operacional

Criar commit final das alterações de T045/T051/documentação e fazer push normal para `origin/feature/fase3-observabilidade-datadog`, sem force push. Depois disso, a spec 003 estará completa; qualquer trabalho futuro deve ser tratado como nova feature/fatia, especialmente migração corporativa, validação EKS real e entrega audiovisual.

---

## Encaminhamento após a spec 003 — handoff de implementação corporativa

Em 2026-12-04 foi criado `docs/development/phase-3-corporate-implementation-handoff.md`, específico para implementar as pendências da spec 004 mesmo com custos AWS/Datadog. Ele registra o estado verificado dos quatro repositórios, a ausência de proteções nos três novos repos, a necessidade de abrir/integrar PR da branch de observabilidade, a virada de estratégia causada pela remoção da AWS antiga e as ondas de implementação até vídeo/PDF/custos finais.

Não continuar a fase corporativa apenas pelo prompt antigo deste arquivo; usar o handoff específico como fonte operacional inicial.
