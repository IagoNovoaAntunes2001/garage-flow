# Runbook — indisponibilidade, latência, erros e saturação da aplicação

**Escopo:** saúde do backend Garage Flow no Kubernetes, scraping de telemetria, erros HTTP, latência, CPU/memória, restarts e dependências de plataforma.
**Dashboard principal:** `Garage Flow — Operação`.

## 1. Triage inicial

1. Confirmar ambiente/serviço/versão nos filtros do dashboard.
2. Verificar se o problema começou junto de deploy, rollout, restart ou ausência de telemetria.
3. Classificar o sintoma dominante: sem dados, indisponível, erro 5xx, latência, saturação ou restart.
4. Usar `correlationId` para investigar requisições específicas em logs/traces; não transformar esse valor em label de métrica.

Comandos somente leitura em ambiente autorizado:

```sh
kubectl get deploy,pods,hpa -l app=garage-flow -o wide
kubectl describe deploy garage-flow
kubectl get events --sort-by=.lastTimestamp | tail -80
kubectl logs deploy/garage-flow -c backend --since=30m
```

## 2. Ausência de telemetria essencial

Monitor: `Garage Flow — ausência de telemetria essencial da aplicação`.

Checar nesta ordem:

1. O pod existe e está `Ready`? Se não, seguir seção de indisponibilidade.
2. A porta de management `8081` está no container e no Service? `/actuator/prometheus` nunca deve ser esperado na porta pública `8080`.
3. As anotações OpenMetrics continuam no template do Deployment?
4. O Datadog Agent está rodando no node do pod?
5. O scrape usa `http://<pod>:8081/actuator/prometheus` e não a porta pública?
6. Unified tags mudaram indevidamente (`env`, `service`, `version`)?

Somente leitura:

```sh
kubectl get pod -l app=garage-flow -o yaml | grep -A30 'ad.datadoghq.com/backend.checks'
kubectl get pods -n datadog -o wide
kubectl logs -n datadog ds/datadog-agent --since=30m | grep -i openmetrics || true
```

Não corrigir ausência de telemetria expondo `/actuator/prometheus` publicamente. Essa compensação é proibida pelo desenho de segurança.

## 3. Indisponibilidade, readiness ou restarts

Monitores: `Garage Flow — reinicializações anormais de pods` e ausência de telemetria.

Verificar:

- `CrashLoopBackOff`, `OOMKilled`, falha de probe ou erro de migration;
- eventos `Failed`, `BackOff`, `Unhealthy`, `FailedScheduling`;
- uso de memória próximo do limit/request;
- secrets/configmap montados e rollout recente;
- health check do target group usando NodePort `30081`, enquanto tráfego usa `30080`.

Coleta de evidências:

```sh
kubectl describe pods -l app=garage-flow
kubectl get pod -l app=garage-flow -o jsonpath='{.items[*].status.containerStatuses[*].lastState}'
kubectl get events --field-selector involvedObject.kind=Pod --sort-by=.lastTimestamp | tail -80
```

Se a causa for deploy ruim, seguir procedimento de rollback autorizado da pipeline. Não executar `kubectl delete`, scale ou rollout undo sem autorização operacional.

## 4. Latência p95 elevada

Monitor: `Garage Flow — latência p95 elevada em endpoints críticos`.

1. Identificar no dashboard se a latência é geral ou concentrada por rota.
2. Comparar volume de requisições e taxa 5xx; latência com erro pode indicar dependência falhando.
3. Verificar CPU/memória do workload e restarts no mesmo período.
4. Verificar RDS se a integração AWS-Datadog estiver ativa. Se estiver ausente, usar evidência AWS/CloudWatch autorizada fora do Datadog e registrar a lacuna.
5. Comparar com baseline local/homologação. O alvo preliminar da listagem paginada da fase 2 é p95 abaixo de 500 ms, não um SLO formal de todos os endpoints.

Não aumentar réplicas/requests cegamente. Primeiro distinguir CPU, memória, banco, lock, GC, payload ou dependência externa.

## 5. Taxa HTTP 5xx elevada

Monitor: `Garage Flow — taxa elevada de erros HTTP 5xx`.

1. Confirmar volume mínimo de 20 requisições na janela; o monitor foi desenhado para reduzir falso positivo de baixo tráfego.
2. Agrupar visualmente por rota no dashboard, sem introduzir IDs no agrupamento.
3. Buscar logs de erro por janela/ambiente/versão. Se houver uma requisição de teste, usar `correlationId`.
4. Verificar se as falhas são de autenticação/autorização indevidamente classificadas, erro de banco, integração ou exceção de aplicação.
5. Registrar classe técnica e categoria controlada; não copiar stack completa nem payload para o alerta.

## 6. Saturação de CPU/memória

Monitores: `Garage Flow — saturação de CPU do workload`, `Garage Flow — saturação de memória do workload`.

- CPU usa `kubernetes.cpu.usage.total` em nanocores; a consulta divide por `1_000_000_000` antes de comparar com requests em cores.
- Memória compara bytes usados com bytes solicitados.
- Saturation agregada pode ocultar um pod individualmente saturado; usar o widget por pod antes de decidir.

Ações possíveis após diagnóstico e autorização: aguardar HPA, corrigir requests/limits, reduzir carga de teste, corrigir vazamento/ineficiência ou executar rollback. Não editar HPA/deployment diretamente em produção sem pipeline/registro.

## 7. Lacuna AWS no Datadog

RDS, API Gateway e Lambda não possuem integração AWS-Datadog no MVP Terraform. Portanto:

- widgets AWS vazios no dashboard não provam que o recurso está saudável ou indisponível;
- durante incidente autorizado, consultar AWS/CloudWatch por canal autorizado e declarar que a fonte não estava integrada ao Datadog;
- não habilitar integração manual durante incidente sem autorização, menor privilégio revisado e registro de custo/permissões.
- como a organização Datadog é compartilhada, não consultar nem alterar recursos/dashboards do DossiVerde durante a investigação.

## 8. Encerramento do incidente ou falha controlada

Registrar: horário inicial, detecção, ambiente, versão, sintomas, causa, ação, horário de recuperação, monitores afetados e lacunas. Para testes controlados da spec 003, consolidar em `docs/operations/observability-validation.md` sem segredos nem dados pessoais.
