# ADR-002: Comunicação síncrona REST e eventos assíncronos para notificações

**Status**: aceito
**Data**: 2026-12-08
**Contexto relacionado**: RFC-006, `docs/operations/notifications.md`

## Contexto

Há clientes externos (API) e um efeito colateral que não deve bloquear a transação: o aviso de mudança de status por e-mail.

## Decisão

Interação cliente-API e gateway-aplicação por REST síncrono. Notificações usam outbox transacional (`status_notifications`) publicado em SQS FIFO e consumido por Lambda com idempotência em DynamoDB, retry limitado e DLQ, enviando por SES (RFC-006).

## Consequências

- (+) a transação da OS não depende de e-mail; entrega confiável com retry/DLQ.
- (-) entrega at-least-once; duplicatas reduzidas por idempotência, não eliminadas.
- (-) custo e operação de fila, tabela e DLQ (mensagens inválidas exigem tratamento manual).
