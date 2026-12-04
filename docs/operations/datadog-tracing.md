# Tracing e correlação Datadog

**Status em 2026-12-04:** configuração validada no cluster local descartável `garage-flow-obs` e na organização Datadog autorizada. Foram observados init containers, unified tags, logs com identificadores Datadog e spans com `correlation_id`; a validação não cobre EKS/API Gateway/Lambda reais.

## Arquitetura configurada

- O Admission Controller do Datadog é opt-in por label (`mutateUnlabelled=false`) e injeta o Java tracer `v1.69.1`.
- O Agent expõe APM por socket Unix; `portEnabled=false` evita hostPort TCP.
- Unified service tags: `service=garage-flow`, `env=homologacao` na configuração base e `version` igual à tag real da imagem no deploy.
- `DD_LOGS_INJECTION=true` permite enriquecer logs JSON com `dd.trace_id`/`dd.span_id` quando houver trace ativo.
- Somente `x-correlation-id` é capturado como tag de trace (`correlation_id`) em request/response. Nenhum header sensível é capturado indiscriminadamente.
- `remoteConfiguration` permanece desativado na validação controlada.

## Correlação esperada

O identificador de negócio/operação é `X-Correlation-ID`/`correlationId`. Ele é obrigatório em logs HTTP mesmo quando um trace não for retido. Traces adicionam `trace_id`/`span_id` e a tag `correlation_id` quando a instrumentação estiver ativa.

Fluxo esperado em validação autorizada:

1. enviar requisição com `X-Correlation-ID: obs-validation-*`;
2. confirmar o mesmo valor na resposta;
3. localizar log JSON pelo `correlationId`;
4. localizar trace por `correlation_id` e/ou `dd.trace_id`;
5. confirmar `service`, `env` e `version` iguais nos três sinais.

Exemplo de filtros, ajustando ambiente:

```text
service:garage-flow env:homologacao correlationId:obs-validation-0001
```

```text
service:garage-flow env:homologacao correlation_id:obs-validation-0001
```

## Sampling

Nenhuma taxa customizada `DD_TRACE_SAMPLE_RATE`/regra de sampling foi configurada. Com o comportamento padrão documentado do Datadog, o Agent controla head-based sampling com alvo aproximado de 10 traces/s distribuídos entre serviços. Para o volume baixo da validação acadêmica, a expectativa é reter evidências suficientes, mas **não há garantia de que um trace específico seja retido**.

Implicações:

- a ausência de um trace isolado não prova ausência da requisição;
- logs continuam sendo a fonte obrigatória de correlação por `correlationId`;
- não elevar sampling para 100% sem revisar custo, volume e autorização;
- Remote Configuration está desativado, portanto mudanças de sampling exigem mudança versionada/autorizada e rollout, não ajuste remoto pela UI.

## Limitações conhecidas

1. A mutação real do Admission Controller ainda não foi observada em cluster; validar em T029.
2. Tracing do API Gateway/Lambda authorizer não está integrado ao trace backend neste MVP. A correlação ponta a ponta na borda pode ser parcial.
3. O worker assíncrono de notificações não herda automaticamente o trace HTTP da transição de origem. Logs assíncronos precisam manter identificadores técnicos seguros; correlação completa exigiria propagação/contexto adicional em trabalho futuro.
4. Percentis de métricas vêm de histogramas agregáveis, não de spans individuais.
5. Headers `Authorization`, cookies, tokens de tracking/integração, payloads, senhas e documentos completos continuam proibidos em traces/logs.
6. Métricas/traces do DossiVerde na organização compartilhada não devem ser consultados, alterados ou usados como evidência do Garage Flow.

## Verificação autorizada em T029

Sem executar agora, a validação futura deve registrar:

- presença de init container/configuração injetada nos pods;
- `DD_ENV`, `DD_SERVICE`, `DD_VERSION` e `DD_LOGS_INJECTION` esperados;
- `DD_TRACE_AGENT_URL` por socket Unix;
- somente `x-correlation-id` mapeado como `correlation_id`;
- pelo menos uma requisição com log+trace correlacionados ou explicação de amostragem;
- ausência de headers/payloads sensíveis em uma amostra de pelo menos 50 logs/traces.

## Desativação segura

Para desligar apenas tracing do workload, remover a label `admission.datadoghq.com/enabled` em uma mudança autorizada e executar rollout controlado. Para remover o Agent seguir `docs/operations/datadog-agent-install.md`. Não alterar recursos DossiVerde.
