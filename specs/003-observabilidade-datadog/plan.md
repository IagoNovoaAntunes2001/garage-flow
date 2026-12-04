# Plano de implementação: Observabilidade Datadog da fase 3

**Branch**: `feature/fase3-observabilidade-datadog`
**Data**: 2026-12-03
**Especificação**: [spec.md](spec.md)
**Constituição**: versão 3.0.0

## Resumo e contexto técnico

Adicionar observabilidade operacional ao Garage Flow sem alterar regras de negócio: logs JSON correlacionados, traces Java Datadog, métricas técnicas e de OS, coleta Kubernetes/AWS, dashboards, alertas e evidências reproduzíveis. O recorte foi validado contra o enunciado oficial `13SOAT - Fase 3 - Tech Challenge`; os demais requisitos da fase 3 ficam fora desta feature. A implementação deve preservar o monólito modular, segurança, cobertura e performance da fase 2.

A arquitetura escolhida usa stdout JSON, Actuator/Prometheus para métricas, Datadog Agent/Cluster Agent no EKS, injeção controlada do Java tracer pelo Admission Controller, unified service tags e integração AWS padrão quando autorizada. Decisões e alternativas estão em [research.md](research.md).

## Contexto técnico

**Linguagem/Versão**: Kotlin 2.2.21 sobre JVM 17.
**Dependências principais**: Spring Boot 4.0.9, Spring Actuator/Micrometer, SLF4J/MDC, Kubernetes, Helm, Terraform AWS.
**Armazenamento**: PostgreSQL existente; nenhuma tabela nova de negócio prevista.
**Testes**: JUnit 5, MockMvc, Testcontainers PostgreSQL, testes de configuração/manifesto e validação manual documentada.
**Plataforma alvo**: Docker local e AWS EKS/RDS já provisionados na fase 2.
**Tipo de projeto**: API backend/monólito modular com infraestrutura Kubernetes/Terraform.
**Metas de performance**: não regredir o orçamento existente da fase 2; medir impacto da instrumentação nos fluxos críticos antes da liberação.
**Restrições**: sem segredos no repositório; endpoint de métricas não pode virar público; alterações cluster-wide/AWS/Datadog exigem autorização explícita; métricas sem IDs de alta cardinalidade.
**Escala/escopo**: uma aplicação, um cluster EKS de demonstração, uma conta Datadog autorizada, dashboards/alertas mínimos exigidos pela fatia de observabilidade.

## Verificação constitucional

| Gate | Decisão |
| --- | --- |
| Domínio e monólito | Nenhuma regra de OS muda; telemetria entra como porta de aplicação/adapters de infraestrutura, sem dependência do domínio em frameworks. |
| Integridade | Métricas são emitidas após persistência confirmada; reprocessamento/idempotência não deve duplicar contadores. |
| Segurança e API | Endpoint operacional isolado; dados sensíveis proibidos; segredos externos; nenhuma rota pública nova de negócio. |
| Testes | Novos comportamentos terão testes unitários/integração e regressão; build e cobertura de 80% continuam obrigatórios. |
| Operação | Docker local validável; manifests/Helm/Terraform documentados; instalação cluster-wide depende de autorização e permissões. |
| Desempenho | Medição antes/depois nos fluxos críticos; regressão bloqueia liberação conforme constituição. |

Reavaliação após design: o desenho não viola os gates, mas há dependência operacional externa: conta Datadog, chaves, autorização para agente cluster-wide e integração AWS. Essas dependências ficam explícitas nas tarefas e não serão executadas implicitamente.

## Estrutura e responsabilidades

### Documentação desta feature

```text
specs/003-observabilidade-datadog/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── telemetry.md
│   ├── dashboards.md
│   └── alerts.md
└── tasks.md
```

### Código e operação

```text
src/main/kotlin/com/example/techchallenge/
├── shared/infrastructure/observability/       # correlação, configuração e proteção de logs
├── serviceorder/application/                  # porta de telemetria de negócio
├── serviceorder/infrastructure/               # adapter Micrometer e métricas de notificação
└── metrics/                                   # métricas de domínio/operacionais existentes

src/main/resources/
├── application.properties                     # logging estruturado e management seguro
└── application-local.properties               # experiência local compatível

src/test/kotlin/com/example/techchallenge/
├── shared/infrastructure/observability/       # correlação/privacidade/logs
├── serviceorder/                              # métricas de negócio e idempotência
└── support/                                   # validações de actuator/management

k8s/
├── deployment.yaml                            # labels, annotations, portas e probes
├── service.yaml                               # exposição interna adequada
└── datadog/                                   # valores/manifestos revisados do agente

infra/
└── README.md                                  # autorização, permissões, custos e lifecycle

observability/datadog/                         # dashboards/monitores exportados ou codificados
docs/operations/                               # runbooks e evidências operacionais
```

## Sequência

1. Confirmar requisitos externos mínimos e decidir conta/organização Datadog; registrar região, canal de alerta e responsáveis sem segredos.
2. Criar contrato interno de telemetria e testes de privacidade/correlação antes da implementação.
3. Habilitar logs JSON estruturados, preservar correlação e configurar Actuator/Prometheus em canal interno de management.
4. Criar porta de telemetria da aplicação e adapter Micrometer; instrumentar criação, transições, decisões e falhas de notificação/integração com dimensões controladas.
5. Ajustar deployment/service/probes e anotações Datadog sem publicar métricas pelo API Gateway; validar manifests.
6. Definir instalação Helm do Datadog Agent com credenciais externas e permissões revistas; executar somente mediante autorização.
7. Habilitar injeção do Java tracer por Admission Controller com versão fixada e rollout controlado.
8. Configurar coleta OpenMetrics restrita e validar métricas, logs e traces em ambiente autorizado.
9. Habilitar/documentar integração AWS padrão para RDS, API Gateway e Lambda; registrar limitações se DBM/forwarder ficarem fora do MVP.
10. Criar/versionar definições dos dashboards e alertas; testar falha controlada, recuperação e ausência de dados sensíveis.
11. Atualizar README/runbooks/evidências, medir performance e executar quickstart completo.

## Design e rastreabilidade

- [research.md](research.md): inventário atual, decisões e alternativas.
- [data-model.md](data-model.md): campos, métricas, dimensões e regras de cardinalidade/privacidade.
- [contracts/telemetry.md](contracts/telemetry.md): contrato de logs, traces, métricas e endpoint operacional.
- [contracts/dashboards.md](contracts/dashboards.md): widgets mínimos dos dashboards.
- [contracts/alerts.md](contracts/alerts.md): alertas, severidades e conteúdo obrigatório.
- [quickstart.md](quickstart.md): validação local e validação autorizada em Kubernetes/Datadog.

## Complexidade

O Agent e o Admission Controller são componentes cluster-wide e fogem do isolamento atual de deploy no namespace `default`. A complexidade é necessária para observabilidade de Kubernetes/APM, mas exige autorização, revisão de permissões e documentação de remoção. A separação da porta de management adiciona mudanças em probes/service/health check; a alternativa de expor métricas na porta pública é rejeitada por risco de exposição através do API Gateway.

## Riscos e mitigações

| Risco | Mitigação |
| --- | --- |
| Conta atual ser de outro produto | usar conta/organização dedicada ou autorização explícita de segregação |
| Custos por custom metrics/cardinalidade | lista restrita de métricas, labels controlados, revisão de contrato |
| Exposição pública de Actuator | porta interna, teste de rota pública e exposição mínima |
| Telemetria afetar negócio | exportação assíncrona/não bloqueante, testes com coleta desabilitada |
| Alteração cluster-wide sem permissão | tarefa separada de autorização/permissões antes da instalação |
| Perda de traces por amostragem | logs sempre com correlação e documentação da limitação |
| Dashboard manual irreproduzível | exportar/codificar definições em `observability/datadog/` |
