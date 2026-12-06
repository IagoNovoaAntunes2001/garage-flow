# Contrato de alertas: Observabilidade Datadog

**Data**: 2026-12-03
**Fonte**: [spec.md](../spec.md), [data-model.md](../data-model.md)

Os limites abaixo são ponto de partida para validação, não verdades permanentes. Devem ser revisados após baseline real e antes de qualquer uso em produção.

| Alerta | Condição inicial | Severidade | Conteúdo mínimo |
| --- | --- | --- | --- |
| Falha de processamento de OS/notificação | pelo menos 1 falha `lease_expired` ou 3 falhas `delivery_failed` em 10 minutos | alta | ambiente, serviço, categoria de erro, janela, link do dashboard e runbook |
| Erros HTTP elevados | taxa 5xx acima de 5% por 10 minutos com pelo menos 20 requisições | alta | rotas/agregação afetada, ambiente, versão e correlação com deploy |
| Latência elevada | p95 de endpoints críticos acima de 500 ms por 15 minutos | média | endpoint/agregação, comparação com baseline e carga |
| Saturação de workload | CPU acima de 85% ou memória acima de 90% do request por 15 minutos | média | workload, pod/node, réplicas e comportamento do HPA |
| Reinicializações anormais | mais de 2 restarts de pods do workload em 15 minutos | alta | workload, motivo do restart e últimos eventos |
| Indisponibilidade/ausência de telemetria | sem dados essenciais da aplicação por 10 minutos em horário de validação/demonstração | alta | último sinal, ambiente, versão e ações de verificação |
| Falhas de integração externa | crescimento de `garage_flow_integration_errors_total` acima do limite validado | média/alta | integração, categoria controlada e janela |

## Requisitos de qualidade do alerta

- Todo alerta precisa distinguir `env`; alertas de teste não podem ir ao canal de produção.
- Todo alerta precisa ter procedimento inicial documentado em `docs/operations/` ou no próprio monitor.
- Alertas não podem depender de dimensões de alta cardinalidade nem mensagens de erro arbitrárias.
- Devem ser testados por falha controlada e depois retornados ao estado normal.
- Definições exportadas/codificadas devem ficar em `observability/datadog/`.
