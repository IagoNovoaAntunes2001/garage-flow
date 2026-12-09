# Tarefas: Fase 3 corporativa do Garage Flow

**Entrada**: documentos em `specs/004-fase-3-corporativa/`
**Pré-requisitos**: [plan.md](plan.md), [spec.md](spec.md), [gap-analysis.md](gap-analysis.md), [repo-inventory.md](repo-inventory.md)
**Importante**: estas tarefas incluem ações externas sensíveis. Criar repositórios, alterar proteções, aplicar Terraform, criar/alterar backends ou state, instalar agente Kubernetes ou publicar vídeo exige autorização explícita no momento da execução.

## Convenção de caminhos

- `garage-flow:` = repositório atual/aplicação.
- `garage-flow-auth-lambda:` = repositório futuro da function.
- `garage-flow-infra-kubernetes:` = repositório futuro de plataforma/Kubernetes.
- `garage-flow-infra-database:` = repositório futuro de banco.
- `[P]` indica tarefas que podem avançar em paralelo quando dependências estiverem prontas.

## Fase 1 — Setup, decisões e proteção contra perda

- [x] T001 DECIDIDO 2026-12-03: nomes seguem o padrão proposto (`garage-flow-auth-lambda`, `garage-flow-infra-kubernetes`, `garage-flow-infra-database`, `garage-flow` como app); visibilidade pública seguindo o repo atual; `develop`=homologação, `main`=produção; `garage-flow` continua como repo da aplicação; conteúdo dividido por escopo, sem duplicar entre repos.
- [x] T002 DECIDIDO 2026-12-03: notificações serão implementadas como serverless de fato (fila/eventos + function + serviço de email gerenciado), no repositório de functions — ver T075–T081.
- [x] T003 Registrar baseline do monorepo em `docs/operations/phase-3-baseline.md`: commit, branches, workflows, environments, recursos Terraform conhecidos, custos e evidências da fase 2.
- [x] T004 ENCERRADO/ATUALIZADO 2026-12-04: backup externo do state antigo não está disponível — o diretório documentado `~/.garage-flow-state-backups` existe mas está vazio, e a leitura de metadados do bucket original a partir do projeto AWS atualmente acessível retornou acesso negado/`AllAccessDisabled`, sem download de state. Como a infraestrutura antiga já havia sido removida, a estratégia passa a ser reprovisionamento greenfield; evidências e ressalvas em `docs/operations/terraform-state-backup-inventory.md` e ADR-005.
- [x] T005 [P] Auditar arquivos que serão copiados para novos repos quanto a segredos, dados reais, chaves e variáveis locais, registrando resultado em `docs/operations/repo-split-secret-audit.md`.
- [x] T006 [P] Criar templates/locais formais para RFCs e ADRs em `garage-flow:docs/architecture/rfc/` e `garage-flow:docs/architecture/adr/`.
- [x] T007 Produzir contrato-alvo entre repositórios em `garage-flow:docs/architecture/phase-3-repo-contracts.md`, cobrindo outputs Terraform, secrets, claims JWT, endpoints e ordem de deploy.
- [x] T008 Criar threat model/privacy review do fluxo CPF em `garage-flow:docs/security/cpf-auth-threat-model.md`, incluindo minimização de CPF em JWT, logs, métricas e banco.

## Fase 2 — Fundação de repositórios e governança

- [x] T009 Após autorização, criar os repositórios `garage-flow-auth-lambda`, `garage-flow-infra-kubernetes` e `garage-flow-infra-database` com branches `main` e `develop`.
- [x] T010 CONCLUÍDO 2026-12-04: proteção de `main` e `develop` verificada nos quatro repositórios com PR obrigatório, checks `build`/`branch-policy`, `strict=true`, sem force push/deletion e enforce admins; evidência em `docs/operations/repository-access.md`.
- [x] T011 CONCLUÍDO 2026-12-08: `soat-architecture` confirmado via API GitHub com permissão `write` nos quatro repositórios. Evidência em `garage-flow:docs/operations/repository-access.md`.
- [x] T012 CONCLUÍDO 2026-12-04: skeletons de CI/CD criados e integrados nos três novos repositórios pela PR #1 de cada repo, com validações locais, Terraform fmt/validate/plan sem backend/credenciais e sem apply.
- [x] T013 CONCLUÍDO 2026-12-04: convenção única definida em `docs/architecture/phase-3-tagging.md` com `project=garage-flow`, `env=homologacao|producao|shared`, `owner=garage-flow-team`, `cost-center=fiap-soat`, `service` e regras de nomes/states; defaults aplicados aos skeletons Terraform dos três novos repositórios.

## Fase 3 — História 1: autenticação de cliente por CPF (P1)

**Teste independente**: CPF válido/ativo recebe JWT; CPF inválido, inexistente ou inativo não recebe; rotas sensíveis rejeitam token inválido e impedem acesso a dados de outro cliente.

- [x] T014 CONCLUÍDO 2026-12-04: contrato público especificado em `garage-flow-auth-lambda:docs/openapi-auth.yaml`, incluindo entrada, respostas 200/401/429/500, claims do token e expectativa de rate limit/privacidade.
- [x] T015 CONCLUÍDO 2026-12-04: testes unitários de CPF criados e passando em `garage-flow-auth-lambda:tests/test_cpf_validation.py`, cobrindo formato, dígitos, máscara, nulos, unicode, quebra de linha e entradas maliciosas.
- [x] T016 CONCLUÍDO 2026-12-04: validação estrita de CPF implementada em `garage-flow-auth-lambda:src/garage_flow_auth/cpf.py`; testes comprovam que entrada inválida não chama repositório nem dependências runtime.
- [x] T017 CONCLUÍDO 2026-12-04: testes de cliente ativo/inexistente/inativo criados e passando em `garage-flow-auth-lambda:tests/test_customer_lookup.py` com fake/repositório controlado.
- [x] T018 CONCLUÍDO 2026-12-04: acesso mínimo implementado com consulta parametrizada read-only de id/status e wiring lazy de Secrets Manager/PostgreSQL em `runtime.py`, sem logar CPF/segredos; validação de rede/IAM/deploy permanece em T021/T045.
- [x] T019 CONCLUÍDO 2026-12-04: testes de emissão/validação JWT criados e passando em `test_jwt_issue.py`, cobrindo assinatura, expiração, issuer, audience, role, subject UUID e ausência de CPF.
- [x] T020 CONCLUÍDO 2026-12-04: emissão JWT CUSTOMER implementada em `jwt_tokens.py` com subject UUID técnico, issuer/audience próprios, expiração curta e sem CPF completo nas claims.
- [x] T021 CONCLUÍDO 2026-12-06: empacotamento, Terraform, roles/logs/SGs, function e authorizer foram provisionados em homologação; driver usa CA RDS verificado e a conexão TLS real foi comprovada no bootstrap/homologação.
- [x] T022 CONCLUÍDO 2026-12-06: API/stage/NLB, rota pública de login, rotas ADMIN/CUSTOMER protegidas por authorizer, permissões de invoke e access log sanitizado foram provisionados e exercidos em homologação. Rate limit por IP/WAF segue como risco/decisão posterior, fora do escopo original desta integração.
- [x] T023 CONCLUÍDO 2026-12-04 na camada da aplicação: decoder valida segregadamente issuer/audience/role/subject CUSTOMER e rotas `/api/v1/customer/service-orders` exigem role CUSTOMER; integração do authorizer/API Gateway em homologação permanece em T022/T027.
- [x] T024 CONCLUÍDO 2026-12-04: autorização por dono implementada na aplicação real (`com.example.techchallenge`, caminho legado da task estava divergente); `sub` UUID do token CUSTOMER filtra consulta/detalhe das próprias OS e acesso cruzado retorna 404.
- [x] T025 CONCLUÍDO 2026-12-04: `docs/security/customer-token-migration.md` define matriz de rotas, convivência até expiração/revogação, limites e critério explícito de corte, sem alterar links já emitidos.
- [x] T026 CONCLUÍDO 2026-12-04: `CustomerServiceOrderAuthorizationIntegrationTest` cobre acesso autenticado do próprio cliente, acesso cruzado negado, token ausente/malformado/expirado/secret/issuer/audience/subject inválidos e regressão ADMIN.
- [x] T027 CONCLUÍDO 2026-12-06: fluxo validado em homologação AWS/EKS real com massa sintética: login CPF, JWT CUSTOMER sem CPF, abertura/consulta de OS, isolamento por dono, tracking/aprovação e logs recentes sem CPF completo/JWT/segredos.
- [x] T028 [US1] Atualizar threat model e documentação final de autenticação com decisões de claims, expiração, revogação/limitações e proteção contra enumeração.

## Fase 4 — História 2: quatro repositórios com CI/CD e deploy por ambiente (P1)

**Teste independente**: PR não aplica mudanças destrutivas; merge em `develop` publica homologação; merge em `main` publica produção; branches protegidas bloqueiam push direto.

- [x] T029 CONCLUÍDO 2026-12-04: inventário documental greenfield criado em `garage-flow-infra-database:docs/state-inventory.md` e `garage-flow-infra-kubernetes:docs/state-inventory.md`, registrando a ausência de state antigo aproveitável; ambos foram posteriormente reconciliados com o provisionamento de homologação.
- [x] T030 CONCLUÍDO 2026-12-06: estrutura, provider, CI offline, backend remoto e key shared de `garage-flow-infra-database` foram criados/validados; pipeline de plan real/CD permanece em T033.
- [x] T031 CONCLUÍDO 2026-12-06: RDS/SG/subnet/TLS/backup/secrets foram extraídos e provisionados; bancos lógicos, roles/grants mínimos e valores secretos foram inicializados fora do state e comprovados com TLS/negação de escrita.
- [x] T032 CONCLUÍDO 2026-12-06: banco provisionado no state greenfield `garage-flow-infra-database/shared/terraform.tfstate`; plano de conferência posterior ficou em 0 add/0 change/0 destroy.
- [ ] T033 PARCIAL 2026-12-09: plan e apply de homologação ativos e validados no CI; falta produção (manual/aprovada). [US2] Configurar pipeline CI/CD de banco com plan em PR, apply automático em homologação na `develop` e produção na `main`, usando environments/approvals adequados.
- [x] T034 CONCLUÍDO 2026-12-06: estrutura da plataforma, bootstrap de backend, roles iniciais, bucket/state remotos e CI offline foram criados/validados; pipeline de plan real/CD permanece em T037.
- [ ] T035 PARCIAL 2026-12-07: VPC/EKS/ECR, endpoint privado Secrets Manager, API/stage/NLB/VPC Link, rotas, Pod Identity e CSI foram extraídos/provisionados. A capacidade foi corrigida pela ADR-007 com Cluster Autoscaler aplicado/instalado e validação aprovada: HPA 2→3, node dinâmico 2→3, terceira réplica Ready sem intervenção, retorno a 2 réplicas/2 nodes. Permanecem pendentes somente os demais escopos de extração/hardening/runners/CI, não a elasticidade do cluster.
- [x] T036 CONCLUÍDO 2026-12-06: plataforma provisionada no state greenfield `garage-flow-infra-kubernetes/shared/terraform.tfstate`; reconciliação posterior após W2 terminou em `No changes`.
- [ ] T037 PARCIAL 2026-12-09: plan e apply de homologação ativos e validados no CI; falta produção. [US2] Configurar pipeline CI/CD da infraestrutura Kubernetes com plan em PR, deploy automático de homologação na `develop` e produção na `main`.
- [x] T038 CONCLUÍDO 2026-12-08: `infra/*.tf`, `infra/authorizer` e guards removidos; `infra/README.md` virou nota de transição com links; step de CI correspondente removido. [US2] Reorganizar `garage-flow` removendo configuração Terraform extraída somente após validação dos states novos, mantendo notas de transição/reprovisionamento e links para os repos de infraestrutura.
- [ ] T039 PARCIAL 2026-12-08: workflow/guardas escritos e desligados por variavel; ver `docs/operations/cicd.md`. [US2] Ajustar pipeline da aplicação em `garage-flow:.github/workflows/ci.yml` para build/test/scan em PR e deploy automático de homologação na `develop` e produção na `main`.
- [x] T040 CONCLUÍDO 2026-12-04: workflow `branch-policy` presente no repo principal e adicionado/integrado nos três novos repositórios pelas PRs #1, reforçando origem/destino de PRs e convenção GitFlow.
- [ ] T041 PARCIAL 2026-12-08: environments, variáveis, role de plan e TF_VARS_CONTENT criados nos repos de infra; faltam variáveis do app e de produção. Ver `docs/operations/cicd.md`.
- [ ] T042 PARCIAL 2026-12-04: `docs/operations/phase-3-rollback.md` e `garage-flow-infra-database:docs/database-bootstrap.md` definem ordem/restore localmente; faltam snapshot/state e ensaio real.
- [ ] T043 PARCIAL 2026-12-04: PRs dos três novos repositórios acionaram `build` e `branch-policy` antes do merge, e a proteção efetiva foi verificada pela API nos quatro repos; falta somente validação end-to-end controlada/autorizada de bloqueio de push direto.
- [ ] T044 PARCIAL 2026-12-09: apply de homologação validado em database, kubernetes e auth-lambda; deploy da app falha no kubectl (endpoint EKS restrito ao IP do operador; runners do GitHub não alcançam). Ver `docs/operations/cicd.md`. [US2] Validar deploy automático de homologação e produção com mudança pequena e reversível em cada repositório.

## Fase 5 — História 3: infraestrutura cloud obrigatória reproduzível (P1)

**Teste independente**: Terraform separado provisiona/controla API Gateway, function, RDS e Kubernetes sem recriação indevida e com evidência de escalabilidade.

- [x] T045 CONCLUÍDO 2026-12-06: desenho e conectividade Lambda→endpoint Secrets Manager/RDS privado foram comprovados; RDS exige TLS, aplicação/auth usam CA verificado e credencial readonly teve escrita negada em banco real.
- [ ] T046 PARCIAL 2026-12-04: ADMIN/CUSTOMER explicitamente protegidos e login publico limitado no stage; tracking/aprovacao seguem token opaco na aplicacao, `$default` so e ativado na segunda passagem. Falta validacao de rate limit por IP/risco, CORS, gateway real e ambientes.
- [x] T047 CONCLUÍDO 2026-12-07: envelope 2–3, rollout sem surge e critérios foram registrados e validados no EKS real. A primeira carga reprovou a capacidade fixa porque a terceira réplica ficou `Pending`; a ADR-007 corrigiu o desenho com Cluster Autoscaler. A repetição controlada foi aprovada: HPA escalou 2→3, o autoscaler provisionou o terceiro node automaticamente, a réplica ficou Ready sem intervenção, não houve OOMKill/restarts, o HPA retornou 3→2 e o node extra foi removido, terminando em aplicação 2/2 e 2 nodes. Evidência em `garage-flow:docs/architecture/hpa-load-validation.md` e `garage-flow-infra-kubernetes:docs/cluster-autoscaler.md`.
- [x] T048 CONCLUÍDO 2026-12-08: decisão registrada em `docs/architecture/adr/008-isolamento-homologacao-producao-compartilhado.md` (RFC-004). [US3] Decidir e implementar isolamento homolog/prod compartilhado ou separado, registrando custo, riscos e justificativa em RFC/ADR.
- [x] T049 CONCLUÍDO 2026-12-08: ensaio real de snapshot/restore (7 min, 16.16, privado) registrado em `garage-flow-infra-database:docs/backup-restore.md`. [US3] Revisar backup/retenção/restauração do RDS e registrar procedimento de restore testado ou justificativa acadêmica em `garage-flow-infra-database:docs/backup-restore.md`.
- [x] T050 CONCLUÍDO 2026-12-08: `docs/architecture/single-points-of-failure.md` (PR #59). [US3] Revisar single points of failure conhecidos — NAT único, RDS Single-AZ e nós mínimos — e documentar aceite ou melhoria com custo.
- [x] T051 CONCLUÍDO 2026-12-08: plans database (No changes), kubernetes (0/3/0, só bump de add-ons) e auth-lambda (0/3/0, hash do zip), sem destroy/recreate; plan verde no CI via OIDC. [US3] Executar validação final de `terraform plan` dos dois repositórios de infraestrutura mostrando ausência de destroy/recreate inesperado após a separação.
- [ ] T052 [US3] Validar que a aplicação em Kubernetes conecta banco, secrets e gateway nos ambientes usando somente configuração gerenciada por pipelines.

## Fase 6 — História 4: observabilidade corporativa (P1)

**Teste independente**: requisitos e evidências de `specs/003-observabilidade-datadog/` concluídos no ambiente AWS/EKS autorizado, sem duplicar especificação aqui.

**Reconciliação 2026-12-04**: a spec 003 está concluída no recorte local/kind e foi integrada pela PR #35. Por isso T053 permanece concluída, mas T054–T058 continuam abertas: dashboards, alertas, evidências, custos e validação cruzada precisam ser revalidados no EKS/AWS real. Nenhuma evidência kind deve ser apresentada como validação EKS.

- [x] T053 [US4] Concluir a fundação local e US1 da spec 003 (`T003`–`T019` de `specs/003-observabilidade-datadog/tasks.md`) com testes locais e sem custo externo.
- [x] T054 CONCLUÍDO 2026-12-07: instalação/configuração Kubernetes/AWS concluída no EKS real `garage-flow-shared` com chart `3.279.0`, Agent/Cluster Agent `7.84.6`, admission controller operante, correção Terraform de rede TCP 8000, `configMode=service` compatível com PodSecurity e rollout final `2/2` instrumentado. Evidência em `docs/operations/observability-validation.md`.
- [x] T055 CONCLUÍDO 2026-12-07: dashboards permanecem codificados em `observability/datadog/` e foram revalidados remotamente no EKS real: `4i5-cy6-etf` com 21 widgets e `ixm-ed8-7th` com 11 widgets. O dashboard operacional já recebeu métricas/logs/traces; evidência de volume de OS depende de fluxo de negócio autorizado.
- [x] T056 CONCLUÍDO 2026-12-07: os 9 monitores estão presentes; o monitor de p95 disparou durante a validação controlada por cold start pós-rollout e recuperou para `OK` às 21:55:05Z, evidenciando detecção e retorno. O alerta de memória permanece como achado operacional real e exige decisão de capacidade/JVM, não supressão.
- [ ] T057 PARCIAL 2026-12-07: evidências sanitizadas de logs, traces, métricas e dashboards no EKS real foram registradas em `docs/operations/observability-validation.md`; a demonstração em vídeo continua pendente na fase de entrega.
- [ ] T058 PARCIAL 2026-12-07: validação cruzada de logs/traces/métricas/tags foi registrada, e a configuração mantém coleta restrita/cardinalidade controlada. Falta consolidar custos recorrentes no billing/console Datadog e fechar a revisão final de desativação/capacidade.

## Fase 7 — História 5: documentação, evidências e entrega (P2)

**Teste independente**: avaliador externo encontra arquitetura, decisões, modelo relacional, execução/deploy e evidências em cada repo e no PDF final.

- [x] T059 [P] [US5] Criar diagrama de componentes da fase 3 em `garage-flow:docs/architecture/phase-3-components.md`, cobrindo nuvem, API Gateway, Lambda, aplicação, RDS, Kubernetes e Datadog.
- [x] T060 [P] [US5] Criar diagrama de sequência de autenticação CPF e abertura de OS em `garage-flow:docs/architecture/phase-3-sequences.md`.
- [x] T061 [P] [US5] Criar RFCs relevantes em `garage-flow:docs/architecture/rfc/`: nuvem, autenticação CPF/JWT, separação de repositórios, estratégia de ambientes e observabilidade/custos.
- [x] T062 [P] [US5] Criar ADRs permanentes em `garage-flow:docs/architecture/adr/`: monólito modular, comunicação, HPA/Karpenter, autenticação customer/admin, separação monorepo→multi-repo com reprovisionamento greenfield e Datadog.
- [x] T063 [US5] Criar justificativa formal do banco, modelo relacional, relacionamentos, ajustes da fase 3 e diagrama ER em `garage-flow:docs/database/relational-model.md` e `garage-flow:docs/database/er-diagram.md`.
- [x] T064 [P] [US5] Atualizar README completo da aplicação em `garage-flow:README.md` com propósito, tecnologias, execução local, deploy, diagrama e links Swagger/Postman.
- [x] T065 [P] [US5] Criar README final em `garage-flow-auth-lambda:README.md` com propósito, tecnologias, testes, empacotamento, deploy, diagrama e contrato do endpoint.
- [x] T066 [P] [US5] Criar README final em `garage-flow-infra-kubernetes:README.md` com arquitetura, dependências, ordem de apply, outputs, pipelines e custos.
- [x] T067 [P] [US5] Criar README final em `garage-flow-infra-database:README.md` com arquitetura, backup/restore, dependências, pipelines e guardrails.
- [x] T068 [US5] Atualizar OpenAPI/Postman/Insomnia da fase 3 em `garage-flow:docs/api/`, incluindo autenticação CPF e rotas protegidas.
- [x] T069 [US5] Criar roteiro do vídeo de até 15 minutos em `garage-flow:docs/submission/phase-3-video-script.md`, cobrindo exatamente autenticação, pipeline, deploy, APIs protegidas, dashboard, logs e traces.
- [ ] T070 [US5] Gravar, revisar e publicar vídeo no YouTube/Vimeo como público ou não listado; registrar link e evidências em `garage-flow:docs/submission/`.
- [ ] T071 [US5] Revisar os quatro repositórios contra checklist do enunciado: código, CI/CD, README, Dockerfile quando aplicável, deploy ativo, Swagger/Postman e diagramas.
- [x] T072 CONCLUÍDO 2026-12-08: `gh api .../collaborators/soat-architecture/permission` retornou `write` nos quatro repositórios. [US5] Confirmar novamente presença de `soat-architecture` nos quatro repositórios e registrar evidência final.
- [ ] T073 PARCIAL 2026-12-08: PDF gerado com links, acesso e ambientes; falta o link do vídeo (T070). [US5] Criar PDF único para o portal em `garage-flow:docs/submission/phase-3-submission.pdf` ou exportação equivalente, contendo links dos quatro repos, vídeo, documentação e confirmação de acesso.
- [ ] T074 PARCIAL 2026-12-08: retrospectiva escrita em `docs/operations/phase-3-cost-retrospective.md`; faltam valores reais de billing (seção 5). [US5] Executar retrospectiva/checagem final de custos AWS+Datadog e documentar o que permanece ativo, o que pode ser desligado e como reaprovisionar.

## Fase 4B — Notificações serverless (decisão confirmada em 2026-12-03)

**Teste independente**: mudança de status de OS em homologação gera evento consumido pela function e email enviado via serviço gerenciado, sem depender de SMTP embutido na aplicação; falha no envio não perde o evento.

- [x] T075 [US1] Desenhar fluxo de notificações serverless em `garage-flow:docs/architecture/rfc/` e `garage-flow-auth-lambda:docs/notifications-design.md`: outbox da aplicação → publicação em fila/barramento (ex.: SNS/SQS ou EventBridge) → function consumidora → envio via serviço de email gerenciado (ex.: SES), com DLQ e retries.
- [x] T076 [US1] Provisionar fila/barramento, DLQ, permissões mínimas e serviço de email no Terraform do repositório de functions ou de plataforma, conforme contratos de T007.
- [x] T077 [P] [US1] Criar testes da function de notificações em `garage-flow-auth-lambda:tests/` cobrindo payload válido, payload malformado, template de email, idempotência e falha com reprocessamento.
- [x] T078 [US1] Implementar function de notificações em `garage-flow-auth-lambda:src/` até os testes passarem, sem dados pessoais desnecessários em logs.
- [x] T079 [US1] Adaptar a aplicação em `garage-flow:src/main/kotlin/` para publicar eventos de mudança de status na fila/barramento, mantendo o outbox como fonte de confiabilidade durante a transição; remover/aposentar envio SMTP direto somente após validação.
- [x] T080 [US1] Validar end-to-end em homologação: mudança de status → evento → function → email recebido em caixa de teste, incluindo cenário de falha/DLQ. Evidência sanitizada em `docs/operations/notifications.md` (2026-12-07).
- [x] T081 [US1] Documentar rollback, compatibilidade com `status_notifications` existentes e operação/custos em `garage-flow-auth-lambda:README.md` e `garage-flow:docs/operations/notifications.md`.

## Dependências críticas

- T009–T013 dependem de aprovação explícita e decisões T001–T002.
- T021–T023 dependem de contratos T007 e infraestrutura mínima disponível.
- T029–T037 devem ser executados com extrema cautela; nenhum apply destrutivo é permitido sem plano revisado.
- T038 só pode ocorrer depois de T032 e T036 validados.
- T053–T058 dependem da spec 003 e de autorizações externas.
- T069–T073 dependem de fluxo funcional em pelo menos homologação.
- T075–T081 (notificações serverless) dependem dos contratos de T007 e da infraestrutura base reprovisionada; devem ser demonstrados no vídeo se o prazo permitir.

## Estratégia de implementação recomendada

1. Fechar decisões T001–T008 antes de criar repositórios.
2. Reprovisionar Terraform greenfield com backends/states separados antes de implementar novas integrações profundas — sem duplicar recursos entre states nem conteúdo entre repositórios.
3. Implementar Lambda e autenticação de forma independente, com testes locais/fakes primeiro.
4. Completar observabilidade local antes de instalar agentes reais.
5. Só gravar vídeo/PDF depois que os fluxos exigidos estiverem funcionando e reproduzíveis.
