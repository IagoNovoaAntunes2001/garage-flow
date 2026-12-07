# Operação de notificações serverless

**Status:** validado end-to-end em homologação em 2026-12-07; operação ativa de forma controlada.

## Arquitetura e compatibilidade

A mudança de status continua gravando `status_notifications` na mesma transação da ordem. Com `NOTIFICATION_TRANSPORT=sqs`, o worker publica o evento na fila FIFO e marca a linha como `PUBLISHED`; com `smtp`, o worker legado mantém o terminal `SENT`. `PUBLISHED` significa aceite durável pela fila, não entrega comprovada do e-mail.

Compatibilidade de linhas existentes: linhas `PENDING` são elegíveis para o transporte escolhido na ativação. Linhas `SENT`/`FAILED` não são reprocessadas automaticamente. Linhas `PROCESSING` herdadas do worker SMTP devem ser inspecionadas/drenadas antes da troca de transporte; não assumir que serão migradas automaticamente para publicação SQS.

O contrato, idempotência, DLQ e rollback da function estão detalhados em `garage-flow-auth-lambda:docs/notifications-design.md` e na decisão proposta em `docs/architecture/rfc/006-notificacoes-serverless.md`.

## Configuração da aplicação

Variáveis relevantes:

- `NOTIFICATIONS_ENABLED`: master switch; permanece `false` no manifest versionado;
- `NOTIFICATION_TRANSPORT`: `smtp` ou `sqs`; o manifest já usa `sqs`, mas está inerte enquanto o master switch estiver desligado;
- `NOTIFICATION_SQS_QUEUE_URL`: URL da fila FIFO obtida do output Terraform do repositório das functions; no Git permanece `replace-with-notification-queue-url`;
- `NOTIFICATION_SQS_REGION`: selected Region; homologação usa `us-east-2` salvo nova decisão.

`NOTIFICATIONS_ENABLED=true` exige exatamente um transporte operante. Não habilitar SMTP e SQS ao mesmo tempo. Para renderizar manifests em um checkpoint, exportar também `GARAGE_FLOW_NOTIFICATION_QUEUE_URL`; o script só substitui o placeholder quando a variável estiver presente.

## Ativação em homologação — somente após checkpoint

1. Mergear/revisar os três PRs de notificações.
2. Confirmar plano AWS, custos, backend/state e selected Region.
3. Gerar o zip da function e executar plan/apply aprovado em `garage-flow-auth-lambda` com `enable_notifications=true` e remetente aprovado.
4. Obter `notification_queue_arn`/`notification_queue_url` dos outputs.
5. Aplicar a permissão opt-in no state de plataforma com `enable_homologacao_notifications=true` e o ARN exato.
6. Verificar remetente e destinatário sintético/controlado no SES sandbox.
7. Renderizar manifests com a URL real, aplicar rollout aprovado e somente então ligar `NOTIFICATIONS_ENABLED`.
8. Executar uma mudança de status sintética e observar outbox, fila, logs da function, SES e DLQ.

## Evidência de validação em homologação — 2026-12-07

Validação executada com dados sintéticos e caixa controlada aprovada:

- migration V4 aplicada pela role de migração, que teve a senha desativada novamente depois do uso;
- endpoint interface privado para SQS criado (`3 add, 0 change, 0 destroy`) e DNS privado comprovado dentro dos pods;
- NetworkPolicy ajustada para HTTPS privado e para o endpoint local de credenciais do EKS Pod Identity;
- 7/7 linhas elegíveis do outbox ficaram `PUBLISHED` com `queue_message_id` após a ativação;
- os eventos `RECEIVED` e `IN_DIAGNOSIS` da ordem sintética foram consumidos na ordem esperada e registrados como `SENT` na tabela DynamoDB de idempotência;
- a caixa controlada recebeu o e-mail `IN_DIAGNOSIS`; o Gmail classificou como spam porque remetente `@gmail.com` via SES não tem alinhamento SPF/DKIM do domínio Gmail — isso é limitação de entrega/caixa de teste, não falha SES;
- cinco eventos antigos com destinatários `example.invalid` exerceram retry real; pelo menos dois chegaram à DLQ FIFO após esgotar `maxReceiveCount=5`, validando redrive;
- logs da aplicação e da function não continham recipient, corpo, documento/CPF, JWT nem credenciais nos trechos auditados.

## Falhas e DLQ

- Falha antes do aceite SQS mantém a linha `PENDING` com backoff; após cinco tentativas vira `FAILED`.
- Depois do aceite SQS, falhas da function são reprocessadas até `maxReceiveCount=5`; então a mensagem vai para a DLQ FIFO.
- Payload malformado não deve ser corrigido por redrive cego. Investigar contrato e origem antes de qualquer redrive manual.
- Não apagar mensagens da DLQ nem executar redrive em massa sem autorização operacional explícita.

## Custos e limites

O volume de homologação é baixo. Os principais limites deliberados são batch 10, concorrência máxima 5 da function, retenção de quatro dias na fila principal e 14 dias na DLQ. DynamoDB é on-demand e os registros de idempotência expiram em sete dias. Custos reais só devem ser afirmados depois de cost allocation tags e medição no project.

## Rollback

Rollback antes da ativação é apenas não ligar o master switch. Após ativação:

1. voltar `NOTIFICATIONS_ENABLED=false` ou `NOTIFICATION_TRANSPORT=smtp` em mudança aprovada;
2. aguardar/inspecionar mensagens em voo;
3. desligar o event source mapping somente se necessário;
4. preservar fila, DLQ, logs e tabela para auditoria;
5. não destruir recursos nem apagar state sem autorização destrutiva específica.
