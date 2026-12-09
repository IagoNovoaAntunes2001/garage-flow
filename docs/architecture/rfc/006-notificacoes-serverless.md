# RFC-006: Notificações serverless por outbox, fila FIFO, function e e-mail gerenciado

**Status**: em revisão
**Data**: 2026-12-07
**Autor(es)**: implementação assistida por Devin
**Revisores**: mantenedores do Garage Flow
**Relacionamentos**: T075–T081 da spec 004; decisão D6 do plano da fase 3

## 1. Contexto e problema

A fase 3 exige notificações serverless orientadas a eventos, function consumidora e serviço gerenciado de e-mail. A implementação anterior usa SMTP no worker da aplicação e está desligada em homologação. Ela não atende ao requisito de arquitetura serverless e mistura entrega externa ao processo da API.

## 2. Objetivos e não-objetivos

**Objetivos**:

- preservar o outbox transacional como fonte de confiabilidade antes da fila;
- publicar eventos em Amazon SQS FIFO;
- consumir com Lambda usando retry limitado, falhas parciais de batch e DLQ;
- reduzir duplicatas com idempotência em DynamoDB;
- enviar e-mail pelo Amazon SES;
- manter tudo desligado por padrão até checkpoint de homologação.

**Não-objetivos**:

- sair do sandbox do SES ou habilitar produção;
- criar fan-out multi-consumidor com EventBridge;
- prometer exactly-once;
- apagar o caminho SMTP antes da validação end-to-end.

## 3. Proposta

A aplicação continua gravando `status_notifications` na mesma transação da mudança de status. Um novo worker de transporte `sqs` faz lease na linha e publica payload mínimo na fila FIFO. `orderId` é o grupo FIFO e o id do outbox é a chave de deduplicação/idempotência.

A function em `garage-flow-auth-lambda` valida o contrato, faz claim em DynamoDB e envia e-mail texto pelo SES. A fila possui DLQ FIFO, invisibilidade de 180s, timeout de function de 30s e `maxReceiveCount=5`. O event source mapping usa `ReportBatchItemFailures` para não bloquear mensagens válidas por uma mensagem inválida.

## 4. Alternativas consideradas

| Alternativa | Prós | Contras | Motivo da rejeição/adoção |
| --- | --- | --- | --- |
| SQS FIFO + Lambda + SES | simples, baixo custo, ordenação por OS, consumidor único | throughput FIFO limitado e requer deduplicação | adotada |
| SQS standard | throughput maior | não preserva ordem por OS | rejeitada |
| EventBridge + fan-out | extensível para vários consumidores | custo/complexidade sem segundo consumidor | rejeitada neste recorte |
| SNS + SES/SQS | fan-out simples | ordering/idempotência piores para o caso | rejeitada |
| Manter SMTP no pod | menor mudança | não atende ao requisito serverless | mantido apenas como rollback/transição |

## 5. Segurança e privacidade

O payload contém somente `eventId`, `orderId`, `status`, `occurredAt` e `recipient`. Não inclui documento, nome, telefone ou texto livre. Logs da function não registram recipient nem corpo. A function tem IAM exclusivo e permissões limitadas a consumir a fila, atualizar a tabela de idempotência e enviar pela identidade SES aprovada. A aplicação recebe apenas `sqs:SendMessage` na fila exata via Pod Identity.

## 6. Custos e operação

Recursos adicionais são SQS, DynamoDB on-demand, Lambda, CloudWatch Logs e SES. O volume esperado de homologação é baixo. Concorrência máxima 5 limita consumo e blast radius. Como os recursos estão atrás de feature flags, nenhum custo novo é incorrido antes de apply explícito.

## 7. Plano de implementação e validação

1. PR em `garage-flow-auth-lambda` com consumer, testes, empacotamento e Terraform desligado;
2. PR em `garage-flow` com worker publicador, migration e RFC;
3. PR em `garage-flow-infra-kubernetes` com permissão mínima de publicação, também desligada;
4. após revisão/merges autorizados, checkpoint para plan/apply em homologação;
5. verificar remetente e destinatário sintético no SES sandbox;
6. validar fluxo end-to-end e DLQ antes de aposentar SMTP.

Critérios de aceite: evento publicado uma vez, e-mail recebido no destinatário verificado, duplicata sem segundo envio, falha transitória reprocessada, payload inválido encaminhado à DLQ e logs sem recipient/documento/corpo.

## 8. Questões em aberto

- Qual endereço remetente será verificado no SES?
- Qual destinatário sintético/controlado será verificado para homologação?
- O plano AWS atual confirma todos os serviços necessários sem ativação adicional?

## 9. Desfecho

Em revisão; sem aprovação final nem apply/deploy.
