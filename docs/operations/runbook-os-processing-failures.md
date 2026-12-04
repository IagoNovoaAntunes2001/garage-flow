# Runbook — falhas de processamento e integração de OS

**Escopo:** falhas de notificações de status, decisões externas de orçamento e erros classificados de integração do Garage Flow.
**Monitores relacionados:** `Garage Flow — falha crítica de notificação por lease expirado`, `Garage Flow — falhas repetidas de entrega de notificação`, `Garage Flow — crescimento de erros de integração externa`.
**Dashboard principal:** `Garage Flow — Ordens de serviço`.

## 1. Primeira ação em até cinco minutos

1. Confirmar `env`, `service` e `version` no topo do dashboard; não misturar homologação com produção.
2. Abrir o widget **Notificações enviadas e falhas** e identificar `error_type`.
3. Abrir **Erros de integração por categoria** e identificar `integration`/`error_type`.
4. Confirmar se houve deploy ou reinício recente no dashboard `Garage Flow — Operação`.
5. Se houver correlação de uma requisição de teste/incidente, buscar logs por `correlationId`; nunca usar esse ID como dimensão de métrica.

Consultas Datadog iniciais:

```text
service:garage-flow env:homologacao
@error_type:delivery_failed
```

```text
service:garage-flow env:homologacao correlationId:<id-de-investigacao>
```

Ajustar o ambiente conforme o incidente. Não registrar em evidências documento completo, token, senha, segredo ou payload pessoal.

## 2. Interpretação por categoria

| Sinal | Significado provável | Ação inicial |
| --- | --- | --- |
| `recipient_missing` | cliente não possui e-mail; notificação já nasce `FAILED` | corrigir dados/cadastro ou decisão de negócio; não adianta reiniciar worker |
| `delivery_failed` | SMTP/adaptador indisponível, credencial/configuração inválida ou timeout | validar configuração externa de e-mail e capacidade de conexão; observar retries |
| `lease_expired` | notificação ficou em processamento até expirar e esgotou tentativas | verificar encerramento de pods, worker parado, longas pausas/GC ou instabilidade do banco |
| `validation_failed` | payload/estado inválido classificado | comparar contrato da integração e payload sem copiar dados sensíveis |
| `conflict` / `rejected_conflict` | evento/idempotência conflitante | verificar retry legítimo versus reuso indevido de `eventId` |
| `rejected_stale` | decisão para versão de orçamento que não é mais atual | confirmar fluxo de versões; pode ser comportamento esperado |
| `unauthorized` | token/segredo de integração ausente ou inválido | revisar secret externo; nunca imprimir o valor |
| `unknown` | categoria ainda não classificada | abrir correção de observabilidade se recorrente |

`duplicate` em decisões externas pode ser retry idempotente legítimo. Não tratar duplicidade isolada como incidente sem outros sinais.

## 3. Verificações no workload

Em ambiente autorizado, usar somente leitura inicialmente:

```sh
kubectl get pods -l app=garage-flow -o wide
kubectl describe pods -l app=garage-flow
kubectl logs deploy/garage-flow -c backend --since=30m
kubectl get events --sort-by=.lastTimestamp | tail -50
```

Verificar:

- pods `Ready` e restarts recentes;
- probes falhando ou liveness reiniciando o backend;
- erros de conexão com PostgreSQL/SMTP;
- deploy coincidente com o início das falhas;
- se o worker de notificações está habilitado no ambiente.

Não reiniciar pods, alterar secrets, editar filas no banco ou reprocessar notificações sem autorização e sem registrar hipótese/impacto.

## 4. Verificações de dados — somente leitura

A fila de notificações é persistida em `status_notifications`. Em acesso autorizado ao banco, consultar agregados sem selecionar e-mails ou IDs em relatórios compartilháveis:

```sql
SELECT state, last_error, COUNT(*)
FROM status_notifications
GROUP BY state, last_error
ORDER BY COUNT(*) DESC;
```

```sql
SELECT state, COUNT(*), MIN(created_at), MAX(created_at)
FROM status_notifications
WHERE created_at > now() - interval '1 hour'
GROUP BY state;
```

Se for indispensável inspecionar um ID técnico, usar somente em canal restrito de incidente e não copiar dados pessoais para tickets/evidências.

## 5. Recuperação esperada

1. Corrigir a causa externa ou de configuração.
2. Aguardar o ciclo do worker; a implementação atual usa polling e retries com backoff de aproximadamente um minuto para falhas de entrega.
3. Confirmar no dashboard que `delivery_failed` para de crescer e `status_notifications_sent` volta a aumentar.
4. Confirmar que o monitor volta a `OK`; registrar horário de disparo, detecção, recuperação, causa e ação em `docs/operations/observability-validation.md` quando for falha controlada.
5. Se não houver novos pontos das métricas de falha e o monitor permanecer `Warn`/`Alert`, não interpretar como nova falha automaticamente. Esses contadores são esparsos; sem `default_zero`, avaliações sem dados podem ser ignoradas e o monitor preserva o estado anterior. Verificar se a versão aplicada do monitor contém `default_zero` nas consultas de contagem absoluta antes de investigar o workload novamente.

Não limpar a fila nem marcar notificações como enviadas manualmente. Isso destruiria evidência operacional e poderia violar integridade do fluxo.

## 6. Escalonamento

Escalar para o responsável da plataforma se houver:

- impossibilidade de acessar banco/SMTP/secret;
- suspeita de credencial comprometida;
- correção exigindo migration, alteração de contrato de idempotência ou alteração do separador do hash externo;
- necessidade de reprocessamento em massa;
- impacto em produção ou mistura de telemetria DossiVerde/Garage Flow.

O separador do hash de idempotência em `DecideExternalQuotation.kt` é contrato externo e não deve ser alterado para “corrigir” integração.
