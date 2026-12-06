# Conta Datadog — decisão operacional

**Data**: 2026-12-03
**Status**: decisão inicial com reavaliação obrigatória antes do fim do trial
**Organização conectada via MCP**: `dossiverde`
**Site Datadog**: `datadoghq.com` (US1)

## Decisão

Usar inicialmente a organização Datadog já existente para a validação acadêmica do Garage Flow, desde que os controles de custo e segregação deste documento sejam seguidos.

Essa decisão **não significa garantia de custo zero permanente**. A documentação oficial indica trial gratuito de 14 dias. O UUID da organização sugere criação em 2026-11-29, o que indicaria trial ativo até aproximadamente 2026-12-13, mas isso precisa ser confirmado na interface em **Organization Settings → Plan & Usage/Billing**. Após o trial, o Free tier de infraestrutura é limitado e não cobre todos os produtos necessários ao enunciado — especialmente APM/traces, logs e recursos de containers/Kubernetes.

## Evidências consultadas

- MCP conectado à organização `dossiverde`, site `datadoghq.com`.
- Dashboards existentes pertencem ao DossiVerde.
- Não foram encontradas métricas recentes do Garage Flow.
- Uso recente já existente na organização inclui spans ingeridos/indexados, funções serverless e poucas séries temporais customizadas.
- O acesso MCP desta sessão é somente leitura; ele não será usado para criar ou modificar recursos.

## Segregação obrigatória

Todo recurso, métrica, log, trace, dashboard e monitor do Garage Flow deve usar pelo menos:

- `service:garage-flow`
- `project:garage-flow`
- `env:homologacao` ou `env:producao`, conforme o ambiente real
- `version` com commit/tag/imagem, nunca `latest` como identificação final

Dashboards e monitores devem usar prefixo `Garage Flow —`. Nenhum dashboard, monitor, tag, índice ou pipeline do DossiVerde deve ser alterado.

## Guardrails de custo

1. Confirmar manualmente a data de encerramento do trial antes de habilitar coleta contínua.
2. Usar o menor número possível de nodes/hosts durante a validação.
3. Não habilitar DBM, RUM, Synthetics, Continuous Profiler, Sensitive Data Scanner ou produtos não exigidos pelo enunciado.
4. Restringir métricas OpenMetrics/customizadas à lista do contrato de telemetria.
5. Não usar IDs de OS, correlation IDs, usuários, documentos ou outros valores de alta cardinalidade como tags de métricas.
6. Indexar somente logs necessários à demonstração, preferencialmente com filtro por `service:garage-flow` e retenção curta.
7. Manter amostragem de traces suficiente para demonstrar correlação, reduzindo ou desligando após a validação se necessário.
8. Desativar/desinstalar a coleta quando a demonstração terminar, preservando evidências e documentando a remoção.
9. Revisar Plan & Usage antes e depois da validação, registrando consumo observado sem expor dados sensíveis.

## Chaves e rotação

- Chaves de API/aplicação Datadog nunca devem ser commitadas.
- Para Kubernetes, usar segredo criado fora do versionamento ou integração com gerenciador de segredos autorizado.
- Para automação/API, usar variáveis de ambiente locais ou segredos do GitHub/AWS conforme o fluxo aprovado.
- Rotação recomendada: criar nova chave, atualizar o segredo, validar ingestão, revogar a chave anterior e registrar data/responsável sem incluir valores secretos.

## Critérios de reavaliação

A decisão de usar esta organização deve ser revista se qualquer item ocorrer:

- trial expirado ou ausência de confirmação da data de expiração;
- aparecimento de cobrança ou uso acima do esperado;
- necessidade de operação contínua após a entrega acadêmica;
- mistura/ruído inaceitável com telemetria do DossiVerde;
- necessidade de retenção maior que a do plano gratuito;
- exigência de produtos pagos adicionais para cumprir o enunciado.
