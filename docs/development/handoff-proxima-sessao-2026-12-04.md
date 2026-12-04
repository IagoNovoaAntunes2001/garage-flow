# Handoff para a próxima sessão — Garage Flow fase 3

**Data**: 2026-12-04
**Workspace**: `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow`
**Branch**: `feature/fase3-observabilidade-datadog`
**Estado esperado**: branch sincronizada, working tree limpo, HEAD em torno de `09c6847 docs: registrar canal de alerta configurado`

## Prompt pronto para copiar

```text
Estamos continuando a fase 3 completa do Garage Flow — retomada após validação Datadog controlada.

GUARDRAIL PERMANENTE: se o contexto ficar cheio, pare em estado estável,
atualize `docs/development/phase-3-full-handoff.md` com o estado exato e me
avise antes de trocar de sessão.

Trabalhe apenas em:
`/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow`

Branch esperada:
`feature/fase3-observabilidade-datadog`

Não use nem apague o clone antigo:
`/Users/yasminramosnovoa/IdeaProjects/tech-challenge`

Primeiro confirme:
`git status --short --branch`
`git log --oneline -4`

Estado esperado: branch sincronizada, working tree limpo, HEAD em torno de
`09c6847 docs: registrar canal de alerta configurado`.

Leia primeiro, nesta ordem:
1. `docs/development/phase-3-full-handoff.md` — principalmente sessões 7b–7e.
2. `docs/operations/observability-validation.md`
3. `docs/submission/observabilidade-fase-3.md`
4. `specs/003-observabilidade-datadog/tasks.md`
5. `docs/operations/runbook-os-processing-failures.md`
6. `observability/datadog/monitors.json` e dashboards em `observability/datadog/`

Estado atual resumido:
- T029, T033, T034, T038, T040, T047, T048 e T050 estão concluídas.
- Dashboards aplicados no Datadog:
  - `Garage Flow — Operação` ID `4i5-cy6-etf`
  - `Garage Flow — Ordens de serviço` ID `ixm-ed8-7th`
- Nove monitores `Garage Flow —` foram validados e criados. Canal de e-mail
  escolhido pelo responsável foi configurado diretamente no Datadog; o endereço
  não está versionado e não deve ser copiado para o repositório.
- T038 está concluída, mas T039 ainda não. O monitor de memória já estava em
  `Alert` no workload local e pode ter enviado e-mail real; isso NÃO é a falha
  controlada T039.
- Percentile aggregations foram ativadas para:
  - `garage_flow.http_server_requests_seconds`
  - `garage_flow.service_order_status_duration_seconds`
  `missing_aggregation` desapareceu, mas `p50/p95` ainda retornavam 0 séries em
  2026-12-04T15:47Z enquanto `avg/max/count` tinham dados. Primeira tarefa
  técnica: reconsultar; se persistir, investigar propagação/limitação da
  conversão de buckets Prometheus para DDSketch/OpenMetrics.
- Cluster kind `garage-flow-obs` continua rodando por escolha do responsável.
  Não remover sem nova confirmação explícita. Contexto kubectl:
  `kind-garage-flow-obs`. Workload está no namespace `default`; NodePort público
  `30080`, management `30081`.
- A Datadog application key está somente em `~/.garage-flow-datadog.env`, fora
  do repositório. Nunca imprimir, commitar ou copiar o valor. A API key está no
  cofre AWS existente; também nunca imprimir.
- A organização Datadog é compartilhada com DossiVerde. Não alterar nada do
  DossiVerde; somente recursos `Garage Flow —`/`project:garage-flow`.
- O projeto AWS original do Garage Flow foi removido por custo. O projeto AWS
  atualmente acessível é `192813646576`, sem EKS/ECS/ECR/RDS/EC2 inventariados.
  Não criar infraestrutura AWS sem autorização explícita. Se a sessão AWS
  expirar, pedir confirmação antes de `aws login`.
- Não executar ações destrutivas sem confirmação. Não apagar/resetar trabalho
  alheio.

Próximo passo recomendado:
1. Reconsultar `p50/p95` das duas distribuições e registrar se passaram a ter
   séries.
2. Verificar estado atual dos monitores e se houve notificações reais.
3. Planejar e executar T039 — falha controlada de notificação/integração —
   somente no ambiente local/descartável, com causa, horário, detecção,
   recuperação e evidências registradas. Não confundir com o alerta real de
   memória já existente.
4. Depois seguir T044/T045/T046/T049/T051 e documentar lacunas remanescentes,
   especialmente AWS/EKS real.
```

## Recomendação inicial

Na próxima sessão, comece apenas pela reconsulta dos percentis e pelo estado dos monitores. Isso é rápido e define se T039 já pode ser feita com confiança.
