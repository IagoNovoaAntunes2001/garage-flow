# Handoff — fase 3: observabilidade com Datadog

**Atualizado**: 2026-12-04
**Escopo**: handoff operacional da fatia de observabilidade/Datadog (`specs/003-observabilidade-datadog/`).
**Documento amplo da fase**: `docs/development/phase-3-full-handoff.md` continua sendo o ponto de entrada para o projeto completo.

## Estado operacional final validado

A implementação foi validada sem credenciais reais em Docker local e, com autorização, no cluster Kubernetes local descartável `garage-flow-obs` (contexto kubectl `kind-garage-flow-obs`) usando:

- `service=garage-flow`
- `env=homologacao`
- `project:garage-flow`
- `version=obs-validation-20261203`

A validação Kubernetes **não foi executada em EKS real**. O projeto AWS original da fase 2 foi removido por custo; portanto RDS, API Gateway, Lambda authorizer, Secrets Store CSI real e integração AWS-Datadog permanecem lacunas documentadas, não evidências validadas.

Evidências principais já registradas:

- logs JSON correlacionados por `correlationId` e enriquecidos com identificadores Datadog quando há trace;
- traces/spans com unified tags e somente `x-correlation-id` mapeado como `correlation_id`;
- métricas HTTP, JVM/processo, Kubernetes/HPA e métricas customizadas de OS;
- endpoint Prometheus somente na porta de management `8081`; a porta pública responde `404`;
- dashboards aplicados/reconciliados:
  - `Garage Flow — Operação` ID `4i5-cy6-etf`;
  - `Garage Flow — Ordens de serviço` ID `ixm-ed8-7th`;
- nove monitores `Garage Flow —` aplicados, com canal de e-mail configurado diretamente no Datadog e propositalmente não versionado;
- contadores esparsos de falha corrigidos com `default_zero`; monitores de entrega, integração e lease terminaram `OK` em `2026-12-04T18:27Z`;
- T039 concluída: falha SMTP fictícia detectada em 2min44s, e-mail de alerta confirmado pelo responsável, recuperação operacional local em 47s e eventos `[Recovered]` observados;
- T040 concluída: ausência/retorno de telemetria do Agent demonstrados;
- T049 concluída em Docker local com portas alternativas, sem usar os containers legados `tech-challenge-*`.

A evidência detalhada está em `docs/operations/observability-validation.md`; o resumo de apresentação está em `docs/submission/observabilidade-fase-3.md`.

## Artefatos versionados que devem ser mantidos

| Artefato | Função |
| --- | --- |
| `observability/datadog/dashboard-operacao.json` | fonte desejada do dashboard operacional |
| `observability/datadog/dashboard-ordens-servico.json` | fonte desejada do dashboard de OS |
| `observability/datadog/monitors.json` | fonte versionada dos monitores, sem destinatários externos |
| `observability/datadog/README.md` | convenções de tags, nomes e segregação |
| `k8s/datadog/values.yaml` | configuração mínima do Agent/Cluster Agent, sem segredos |
| `k8s/datadog/secret.example.yaml` | somente nomes/placeholders do secret externo |
| `docs/operations/datadog-agent-install.md` | instalação, verificação e remoção do Agent |
| `docs/operations/datadog-dashboards.md` | aplicação/exportação/reconciliação de dashboards |
| `docs/operations/datadog-cost-cardinality-review.md` | custo, cardinalidade e gatilhos de desativação |
| `docs/operations/datadog-tracing.md` | tracing, sampling e correlação |
| `docs/operations/runbook-*.md` | primeira resposta operacional |

## Permissões necessárias por tipo de operação

### Validação local

Não requer credencial Datadog nem AWS. Requer Docker, Java 17 e Gradle wrapper. Siga `specs/003-observabilidade-datadog/quickstart.md` ou a seção de observabilidade do `README.md`.

### Kubernetes

A instalação do Datadog Agent é cluster-wide e exige autorização explícita. O executor precisa poder criar ou atualizar, no cluster correto:

- namespace `datadog` e secret externo `datadog-credentials`;
- release Helm `datadog-agent`;
- `DaemonSet` do node Agent;
- `ClusterRole`/`ClusterRoleBinding` usados pelo Agent/Cluster Agent;
- webhooks de Admission Controller;
- recursos de socket/volume necessários a logs e APM.

Em kind/minikube, `--set datadog.kubelet.tlsVerify=false` é somente adaptação local descartável. Não usar em EKS sem revisão de segurança. O kind não possui metrics-server; por isso `kubernetes_state.hpa.desired_replicas` pode aparecer como `0` mesmo com HPA correto.

### Datadog

Leitura por MCP não é suficiente para aplicar ou reconciliar recursos. Escrita exige API key e application key fornecidas fora do repositório/canal de chat. Toda mutação precisa ser restrita a recursos `Garage Flow —`, consultas `project:garage-flow`/`service:garage-flow` ou às duas tag configurations `garage_flow.*` já documentadas. Nunca alterar recursos DossiVerde nem revogar chaves compartilhadas.

### AWS

Não há infraestrutura AWS ativa do Garage Flow no estado atual documentado. Não criar EKS/RDS/API Gateway/Lambda nem integração AWS-Datadog sem nova autorização explícita, revisão de custo e desenho de menor privilégio. A integração AWS-Datadog é manual/fora do Terraform MVP e, se um dia existir, deve ficar em state/stack separado.

## Custos e limites relevantes

- Datadog pode cobrar separadamente por hosts/containers, custom metrics/distribuições, logs ingeridos/indexados e spans/traces; custo Datadog é independente de custo AWS.
- A organização é compartilhada. Confirmar trial/plano em **Organization Settings → Plan & Usage/Billing** antes de qualquer nova coleta contínua.
- A validação inicial registrou incremento bruto aproximado de 2,39 MiB de spans ingeridos em uma hora; usar somente como ordem de grandeza em organização compartilhada, não como atribuição contábil exata.
- Não habilitar DBM, RUM, Synthetics, Continuous Profiler, Sensitive Data Scanner ou coleta adicional sem requisito e autorização.
- Não adicionar IDs de OS, correlation IDs, documentos, placas, e-mails, usuários ou IPs como labels de métricas.
- O monitor de memória chegou a disparar no workload local por requests pequenos; esse alerta não é a falha controlada T039.

## Procedimento de desativação segura

Nenhuma etapa abaixo deve ser executada sem confirmação explícita quando afetar cluster, AWS ou Datadog real. Não usar exclusão em massa por prefixo.

1. **Preservar evidências**: confirmar que `docs/operations/observability-validation.md` e `docs/submission/observabilidade-fase-3.md` contêm os horários, IDs não sensíveis e limitações necessários. Exportar snapshots temporários fora do repositório somente se forem necessários e descartá-los com segurança.
2. **Parar tráfego de teste**: interromper geradores de carga e manter `NOTIFICATIONS_ENABLED=false`, salvo se houver motivo operacional explícito para o contrário.
3. **Desligar apenas a instrumentação do workload, se essa for a intenção**: remover `admission.datadoghq.com/enabled` do template do Deployment em uma mudança autorizada e executar rollout controlado. Isso não remove métricas Kubernetes nem o Agent.
4. **Remover a coleta do cluster, quando autorizado**:

   ```sh
   helm uninstall datadog-agent --namespace datadog
   kubectl delete secret datadog-credentials -n datadog --ignore-not-found
   kubectl get clusterrole,clusterrolebinding,mutatingwebhookconfiguration,validatingwebhookconfiguration | grep -i datadog || true
   ```

   Revisar individualmente qualquer webhook/RBAC residual claramente criado pela release antes de remover. Só apagar o namespace `datadog` depois de confirmar que ele não contém outros recursos.
5. **Encerrar o kind local, se o responsável decidir**: o cluster `garage-flow-obs` e o sink `mailpit-t039` foram preservados para evidência. A remoção do cluster elimina essa evidência operacional local e deve ser confirmada explicitamente. O comando conceitual é `kind delete cluster --name garage-flow-obs`, mas ele só deve ser executado após essa confirmação e com o binário/credenciais corretos disponíveis.
6. **Recursos remotos Datadog**: preferir preservar dashboards/monitores enquanto a avaliação estiver em curso. Se a remoção for autorizada, primeiro desativar/mutar monitores para evitar notificações, registrar IDs e exportar definições não sensíveis quando necessário, depois remover individualmente somente os recursos `Garage Flow —` revisados. Nunca remover dashboards, monitores, índices, pipelines, chaves ou integrações do DossiVerde.
7. **Chaves**: revogar somente chaves dedicadas ao Garage Flow criadas para a validação e somente após confirmar que não haverá nova coleta. Não revogar nem rotacionar chaves compartilhadas da organização sem o dono da conta.
8. **AWS futura**: se uma nova infraestrutura for provisionada, desligar primeiro integrações Datadog/roles externas e somente depois destruir a infraestrutura revisada pelo Terraform, preservando state, snapshots e evidências conforme decisão explícita.

## Pendências que não devem ser escondidas

1. Validar em EKS real quando houver projeto AWS autorizado; a validação kind não cobre rede, CSI, RDS, API Gateway, Lambda nem integração AWS-Datadog.
2. Medir impacto operacional com Agent/tracer em cluster real antes de declarar performance de homologação/produção; a medição atual cobre adapter local e fluxo crítico de teste.
3. Recriar/revisar a estratégia de backup do Terraform state antes de qualquer separação de infraestrutura, porque o projeto AWS original foi removido.
4. Não tratar o canal de alerta como versionado: o endereço existe apenas na configuração remota autorizada e não deve ser copiado para o repositório.
