# Impacto de performance da observabilidade

**Data da medição:** 2026-12-03T21:59Z
**Ambiente:** macOS ARM64, OpenJDK/JBR 17.0.14, PostgreSQL 16 em Testcontainers quando aplicável
**Status:** medição local/versionada, sem Datadog Agent real e sem tráfego externo. Não é benchmark de capacidade em EKS.

## Resumo executado

| Medição | Resultado local | Interpretação |
| --- | ---: | --- |
| Adapter Micrometer, mediana | 207 ns por chamada de telemetria | custo unitário bruto do adapter em `PrometheusMeterRegistry` |
| Implementação no-op, mediana | 29 ns por chamada | baseline aproximado do mesmo exercício sem registro |
| Overhead estimado do adapter | **178 ns por chamada** | cerca de 0,18 microssegundo por evento; desprezível frente a fluxos em milissegundos |
| Listagem priorizada com 10.000 OS | **p95 = 15 ms** | igual à medição documentada da fase 2 e muito abaixo do alvo preliminar de 500 ms |

Um fluxo que emite três eventos de telemetria teria overhead da ordem de 0,5 microssegundo por essa medida unitária, antes de considerar scraping/Agent. O custo dominante de observabilidade em produção tende a estar no scrape periódico, serialização de logs e tracer/Agent — não nas chamadas locais do adapter.

## Reprodução da medição unitária

O teste é opt-in para não transformar timing de máquina em gate instável de CI:

```sh
OBSERVABILITY_PERFORMANCE=true ./gradlew --no-daemon test \
  --tests 'com.example.techchallenge.serviceorder.application.ObservabilityPerformanceMeasurementTest' \
  -Pkotlin.compiler.execution.strategy=in-process
```

Saída observada em `build/test-results/test/TEST-com.example.techchallenge.serviceorder.application.ObservabilityPerformanceMeasurementTest.xml`:

```text
OBSERVABILITY_PERF batches=5 operationsPerBatch=2000 instrumentedNsPerOp=207 noopNsPerOp=29 overheadNsPerOp=178
```

Limitações: não é JMH, não isola JIT/GC, usa uma máquina local e mede somente chamadas do adapter com registry em processo. O objetivo é validar ordem de grandeza, não produzir benchmark formal.

## Reprodução do fluxo crítico end-to-end de teste

A listagem priorizada é o fluxo crítico já medido na fase 2. Foi repetida com logs estruturados, métricas HTTP, endpoint Prometheus e instrumentação de negócio presentes:

```sh
PHASE2_PERFORMANCE=true ./gradlew --no-daemon test \
  --tests 'com.example.techchallenge.serviceorder.api.ServiceOrderLifecycleIntegrationTest.measure*' \
  -Pkotlin.compiler.execution.strategy=in-process
```

Saída observada:

```text
PHASE2_PERFORMANCE orders=10000 samples=50 pageSize=20 p95Ms=15
```

Comparação: `docs/architecture/phase-2-performance.md` registrava p95 de **15 ms** em 2026-10-30 no mesmo tipo de ambiente. A nova medição não demonstra regressão no teste controlado e permanece abaixo do orçamento preliminar de **500 ms**. Como não houve execução A/B na mesma JVM, a igualdade numérica deve ser lida como evidência de não regressão prática no teste, não como prova exata de overhead zero.

## Custos operacionais fora do processo medido

Esta medição não cobre:

- CPU/memória do Datadog Agent no node;
- serialização e ingestão real de logs na conta Datadog;
- overhead do Java tracer injetado pelo Admission Controller;
- scraping simultâneo em múltiplos pods;
- tráfego de rede, banco RDS e API Gateway em homologação/produção.

Esses fatores só podem ser avaliados em T029 com autorização. A validação autorizada deve comparar pelo menos uso de CPU/memória do workload, p95 HTTP e eventos de restart antes/depois do Agent/tracer, com a mesma versão de imagem e carga controlada.

## Decisão local

A instrumentação atual é aceitável para prosseguir com artefatos versionados e validação autorizada porque:

1. o overhead unitário medido é da ordem de centenas de nanossegundos por evento;
2. o fluxo crítico com 10.000 OS manteve p95 de 15 ms no teste local;
3. métricas são de baixa cardinalidade e o endpoint não fica público;
4. falha do registry é suprimida pelo adapter e não bloqueia negócio, conforme regressão automatizada anterior.

Bloqueios para conclusão operacional real: medir em cluster autorizado com tracer/Agent ativos e registrar resultado em `docs/operations/observability-validation.md` antes de declarar ausência de regressão em homologação/produção.
