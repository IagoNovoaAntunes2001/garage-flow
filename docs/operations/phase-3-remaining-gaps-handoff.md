# Handoff — lacunas restantes da fase 3

**Data:** 2026-12-07
**Escopo:** fechar as lacunas restantes de homologação e preparar a entrega final/produção.
**Estado base:** notificações serverless validadas end-to-end; T080 concluída; evidências em `docs/operations/notifications.md`.

## Estado atual confirmado

- Aplicação em homologação está saudável em `2/2` réplicas com `NOTIFICATIONS_ENABLED=true`.
- Fila principal de notificações está vazia; DLQ contém 5 mensagens inválidas usadas na validação. Não fazer redrive cego.
- Endpoint VPC interface para SQS foi mantido por decisão operacional e tem custo contínuo pequeno.
- SES ainda está em sandbox e o remetente de teste é um Gmail verificado. Isso é suficiente para homologação, mas não é configuração recomendada de produção.
- Deploys e applies foram manuais/checkpointados. Não afirmar CI/CD automático.
- Nenhum teardown/destroy foi autorizado ou executado.

## Restrições operacionais obrigatórias

1. Não executar `destroy`, teardown, remoção de proteções, force push ou alteração de produção sem autorização explícita.
2. Não usar credenciais amplas como caminho permanente; verificar/executar pelas roles deployer sempre que possível.
3. Não imprimir secrets, senhas, JWTs, CPF/documentos completos ou corpo inteiro de e-mails.
4. Não apagar/redrivar mensagens da DLQ sem análise e aprovação.
5. Antes de qualquer apply, produzir plano salvo e revisar `add/change/destroy`.
6. Trabalhar por PRs pequenos contra `develop`; não mergear sem autorização do usuário.
7. Recursos AWS de custo contínuo devem ser explicitamente mantidos ou removidos por decisão do usuário.

## Prioridade 0 — higiene documental e de branches

Objetivo: deixar a documentação viva consistente antes de abrir novos recortes.

- Decidir o destino do PR #44 (`docs/limpeza-handoffs-fase3`): atualizar, mergear ou fechar como substituído.
- Evitar manter handoffs antigos conflitantes; este documento é o ponto de entrada atual.
- Confirmar checks pós-merge de `develop` nos quatro repositórios.
- Se houver falha de CI pós-merge, corrigir antes de ampliar escopo.

Critério de saída: `develop` verde e um único handoff operacional atual.

## Prioridade 1 — aplicar e validar capacidade com Cluster Autoscaler

Status 2026-12-07: a validação controlada reprovou o envelope 2–3 na capacidade fixa anterior porque a terceira réplica ficou `Pending` por memória. A análise de custos/opções foi concluída e a **ADR-007 escolheu Cluster Autoscaler sobre o managed node group existente**, preservando `min=2 desired=2 max=3` e o HPA 2–3.

A implementação está versionada em `garage-flow-infra-kubernetes`, mas **não foi aplicada nem instalada**:

- Terraform/IAM/Pod Identity: `terraform/cluster-autoscaler.tf`;
- Helm values: `kubernetes/cluster-autoscaler/values.yaml`;
- runbook/custos/critérios: `docs/cluster-autoscaler.md`;
- permissões incrementais da role deployer: `bootstrap/deploy-access/policies/platform-cluster-autoscaler-w3.json.tpl`.

Próximos checkpoints obrigatórios, sem improvisar aumento manual de nodes:

1. revisar/aprovar a concessão incremental W3 da role deployer;
2. revisar plano Terraform do autoscaler com `add/change/destroy` antes de qualquer apply;
3. instalar o controller Helm somente após apply e conferência de versões;
4. validar logs/descoberta e estado basal de 2 nodes;
5. autorizar explicitamente nova carga controlada e observar scale-up de node, terceira réplica `Ready`, scale-down e retorno a 2 nodes.

## Prioridade 2 — Datadog/observabilidade real no EKS

Objetivo: transformar artefatos locais em evidência operacional real.

Lacuna: FR-015/FR-016 ainda estão parciais; não há prova de coleta Datadog no EKS real.

Passos propostos:

1. Revisar a spec 003 e os artefatos em `observability/datadog/` antes de instalar qualquer agente.
2. Confirmar se haverá conta/chave Datadog e como o secret será armazenado; nunca commitar nem imprimir a chave.
3. Planejar instalação mínima do Datadog Agent/admission controller em namespace separado.
4. Validar NetworkPolicy/egresso necessário antes da instalação; não abrir egresso amplo sem justificativa.
5. Instalar em homologação somente após checkpoint explícito de custo/dados.
6. Validar logs, métricas Kubernetes, métricas da aplicação e traces.
7. Conferir dashboards/monitores codificados e corrigir divergências de nomes/tags.
8. Registrar evidências sanitizadas e atualizar FR-015/FR-016.

Checkpoint obrigatório: credenciais Datadog, custo e escopo de coleta.

## Prioridade 3 — CI/CD automatizado por repositório

Objetivo: sair do deploy manual checkpointado para pipeline reproduzível.

Lacuna: FR-006/FR-008 ainda não atendidos.

Sequência recomendada:

1. Inventariar workflows atuais e variáveis/runners legados nos quatro repositórios.
2. Definir contrato de promoção `develop` → homologação e `main` → produção.
3. Começar pelo repositório da aplicação: build/teste/scan já existem; falta publicação controlada e deploy.
4. Em seguida, padronizar functions/infra database/infra kubernetes.
5. Usar OIDC ou roles deployer de menor privilégio; não persistir credenciais amplas em secrets do GitHub.
6. Exigir aprovação manual para apply/deploy em produção.
7. Não remover checkpoints destrutivos; manter plano salvo e evidência.

Critério de saída: ao menos homologação reproduzível por pipeline com aprovação controlada.

## Prioridade 4 — produção e SES adequado

Objetivo: impedir que a configuração de homologação vire acidentalmente produção.

Antes de produção:

1. Escolher domínio próprio para remetente.
2. Configurar e verificar identidade/domínio SES com SPF/DKIM alinhados.
3. Avaliar necessidade de sair do SES sandbox.
4. Definir destinatários reais e estratégia de bounces/complaints.
5. Revisar custos: endpoint SQS, NAT, RDS, nodes, logs e Datadog.
6. Repetir migrations/rollout/validação com dados sintéticos controlados.
7. Validar rollback e operação da DLQ no ambiente final.

## Prioridade 5 — limpeza arquitetural e entrega final

- Concluir T038: remover/isolar `infra/` legado do repositório da aplicação sem quebrar validações.
- Revisar READMEs dos quatro repositórios.
- Atualizar diagramas e de-para final.
- Consolidar evidências sanitizadas de homologação.
- Preparar roteiro de demonstração, vídeo e PDF.
- Confirmar aceite pendente de `soat-architecture` ou registrar a exceção.

## Decisões pendentes para o usuário

1. Manter ou fechar/substituir PR #44.
2. Autorizar validação de carga HPA.
3. Informar se Datadog será usado de fato e fornecer/meios de secret sem expor valor.
4. Definir prioridade entre CI/CD e Datadog caso o prazo esteja curto.
5. Definir domínio/remetente de produção e estratégia SES.
6. Decidir se as 5 mensagens inválidas da DLQ serão preservadas até expiração ou removidas posteriormente.

## Critério de conclusão da fase

A fase só deve ser declarada completa quando cada item estiver comprovado em homologação ou formalmente aceito como exceção:

- HPA/Cluster Autoscaler/capacidade validados ou exceção formalmente aceita;
- observabilidade real validada ou alternativa equivalente decidida;
- CI/CD de homologação reproduzível;
- documentação final e evidências consistentes;
- caminho de produção/SES/custos decidido;
- nenhuma dependência de credenciais amplas ou operação manual não documentada.
