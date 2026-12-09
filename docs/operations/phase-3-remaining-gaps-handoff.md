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

Status 2026-12-07: **concluído em homologação**. A validação inicial reprovou a capacidade fixa; a ADR-007 escolheu Cluster Autoscaler; a implementação foi aplicada/instalada e a validação controlada final foi aprovada.

Evidência resumida:

- W3 apply: `2 added, 0 changed, 0 destroyed`; plataforma: `3 added, 0 changed, 0 destroyed`;
- Helm release `cluster-autoscaler` revisão 1 em `kube-system`, chart `9.61.0`, imagem `v1.37.0`, Deployment `1/1`;
- sob carga controlada, HPA escalou `2→3` por CPU e a terceira réplica ficou inicialmente `Pending` por memória;
- Cluster Autoscaler alterou o ASG de 2 para 3 às 17:10:07Z, sem intervenção manual;
- o terceiro node ficou `Ready` e a terceira réplica ficou `1/1 Running`, sem OOMKill/restarts;
- após remover a carga, HPA retornou para 2 e o node extra foi removido automaticamente; estado final `2/2`, 2 nodes `Ready`, ASG `desired=2`.

Documentos de evidência: `docs/architecture/hpa-load-validation.md`, ADR-007 e `garage-flow-infra-kubernetes:docs/cluster-autoscaler.md`. A próxima prioridade operacional passa a ser Datadog/observabilidade ou CI/CD, conforme decisão de escopo/prazo.

## Prioridade 2 — Datadog/observabilidade real no EKS

Status 2026-12-07: **etapa principal concluída em homologação**. O agente foi instalado no EKS real, o admission controller instrumentou o workload e logs, métricas Kubernetes/HTTP e traces foram confirmados na organização Datadog autorizada.

Evidência resumida:

- chart `datadog` `3.279.0`, Agent/Cluster Agent `7.84.6`, `clusterName=garage-flow-shared`;
- correção Terraform aplicada no repositório de infraestrutura: ingress TCP `8000` do security group do cluster/control plane para o security group dos nodes, permitindo o webhook;
- `configMode=service` escolhido porque `socket` injeta `hostPath`, proibido pelo PodSecurity `restricted`;
- NetworkPolicy `allow-datadog-apm-egress` liberando somente TCP `8126` para o agente/CIDR de Services;
- rollout final `2/2`, pods com init containers Datadog e unified tags `env=homologacao service=garage-flow version=homologacao-1e2c72f`;
- 38 logs correlacionados e spans indexados para os IDs `dd-eks-validation*`; dashboards `4i5-cy6-etf`/`ixm-ed8-7th` intactos; 9 monitores presentes; monitor p95 disparou por cold start e recuperou para `OK` às 21:55:05Z.

Documento de evidência: `docs/operations/observability-validation.md`.

Pendências desta frente:

1. tratar o alerta real de memória/capacidade introduzido ou exposto pela instrumentação antes de produção;
2. consolidar custo/cardinalidade recorrente no billing/console Datadog;
3. validar dashboards de negócio com fluxo de OS autorizado, porque a validação Datadog foi deliberadamente somente leitura.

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
2. Definir se a próxima frente será CI/CD ou tratamento da memória/capacidade observada com Datadog.
3. Definir domínio/remetente de produção e estratégia SES.
4. Decidir se as 5 mensagens inválidas da DLQ serão preservadas até expiração ou removidas posteriormente.

## Critério de conclusão da fase

A fase só deve ser declarada completa quando cada item estiver comprovado em homologação ou formalmente aceito como exceção:

- HPA/Cluster Autoscaler/capacidade validados ou exceção formalmente aceita;
- observabilidade real validada no EKS e ressalvas de memória/capacidade/custo tratadas ou formalmente aceitas;
- CI/CD de homologação reproduzível;
- documentação final e evidências consistentes;
- caminho de produção/SES/custos decidido;
- nenhuma dependência de credenciais amplas ou operação manual não documentada.
