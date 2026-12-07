# De-para da Fase 3 — enunciado × repositório × evidência operacional

**Data da reconciliação:** 2026-12-06
**Escopo:** quatro repositórios Garage Flow e homologação temporária em AWS/EKS.
**Fonte dos requisitos:** `specs/004-fase-3-corporativa/spec.md`, com referências às specs 001–003 para funcionalidades herdadas.
**Natureza deste documento:** reconciliação operacional, sem expor secrets, CPFs completos, tokens, senhas, IP operacional ou account ID.

## Resumo executivo

A resposta curta é: **não, ainda não está tudo completo nos repositórios nem validado de ponta a ponta conforme o enunciado**.

O núcleo mais arriscado já existe e foi validado em homologação real:

- RDS PostgreSQL privado com TLS obrigatório e bancos lógicos separados;
- Lambda de autenticação por CPF e Lambda authorizer;
- API Gateway com rota pública de login e rotas customer/admin protegidas;
- EKS com Pod Identity, Secrets Store CSI Driver, NetworkPolicy, deployment endurecido e imagem imutável;
- fluxo E2E real de autenticação, abertura/consulta de OS, isolamento por dono, tracking e aprovação/início de execução.

As principais lacunas que impedem declarar conformidade final são:

1. **CI/CD automático de homologação/produção ainda não está implementado nos quatro repositórios**; o deploy atual foi manual/checkpointado.
2. **Documentação final, diagramas formais, READMEs completos, vídeo e PDF ainda não estão prontos.**
3. **O convite de `soat-architecture` continua pendente de aceite nos quatro repositórios.**

Datadog já foi instalado e validado no EKS real em 2026-12-07, com logs, métricas e traces correlacionados. Permanecem ressalvas operacionais documentadas: saturação de memória pós-instrumentação e revisão final de custos/cardinalidade.

## Legenda

- **Atendido H** — implementado e validado em homologação AWS real.
- **Parcial** — existe implementação/artefato, mas falta validação, cobertura, automação ou documentação final.
- **Código/teste** — existe no repositório e/ou em testes, mas não foi comprovado no ambiente AWS atual.
- **Ausente** — não foi encontrado artefato suficiente.
- **Externo** — depende de ação fora do repositório, como aceite de convite, publicação de vídeo ou envio ao portal.

## Estado operacional verificado em 2026-12-06

Sem expor valores sensíveis:

- EKS `garage-flow-shared` ativo; 2 nodes x86_64 `Ready`.
- Deployment `homologacao/garage-flow` estável em **2/2 réplicas prontas** após o HPA oscilar 2→4→2 durante o aquecimento.
- Target group do NLB interno com os dois targets **healthy**.
- Secrets montados por CSI/Pod Identity; aplicação não usa secret de bootstrap admin.
- Imagem publicada por digest imutável; scan ECR da tag final r5 com **0 findings**.
- Scan sanitizado de logs recentes da aplicação: **0 CPF completo, 0 JWT, 0 secrets/passwords**.
- Terraform da plataforma reconciliado após W2 com **No changes**.
- HPA voltou sozinho para 2 réplicas; não houve criação de node adicional.

## Leitura de custo em 2026-12-06

Consulta read-only ao Cost Explorer para 2026-12-01 até 2026-12-07, excluindo créditos/refunds:

- total do projeto AWS inteiro: **USD 10,463049813 MTD**;
- serviços com maior gasto no projeto inteiro: CloudTrail USD 3,10838, EKS USD 2,611674306, `EC2 - Other` USD 1,2609443111, WAF USD 1,1661954123, VPC USD 0,671304165, KMS USD 0,668475194, Secrets Manager USD 0,3682244221, EC2 compute USD 0,208, ELB USD 0,1575, DynamoDB USD 0,1203789892, RDS USD 0,0820400923;
- esse total **não é isolado do Garage Flow**: o mesmo projeto AWS contém recursos de outros trabalhos, e o Cost Explorer retornou todo o valor como `project$` vazio/sem tag de alocação;
- uma consulta filtrando `project=garage-flow` retornou **USD 0**, o que indica que a tag de alocação de custo não está ativada/reconhecida no billing, não que o custo real seja zero;
- portanto, o custo exato do Garage Flow permanece **não auditável por tag no billing** neste momento. A recomendação é tratar ativação de cost allocation tags e consolidação de custo como tarefa da próxima sessão, sem alterar billing sem checkpoint.

### Complemento de custo/capacidade em 2026-12-07

Para a decisão de capacidade da ADR-007, foram consultados Cost Explorer e Price List API sem alterar billing nem recursos:

- total observado do projeto AWS em 2026-12-01 até 2026-12-06, excluindo o dia corrente: **USD 17,16845457**; o período é parcial e não deve ser normalizado mentalmente como custo mensal;
- uso `USE2-BoxUsage:t3.small` no período: **USD 1,1495004352**; gp3: **USD 0,1204301056**; NAT Gateway horas/bytes: aproximadamente **USD 2,2394**;
- preço público on-demand em `us-east-2`: `t3.small` **USD 0,0208/h**, `t3.medium` **USD 0,0416/h**, gp3 single-AZ **USD 0,08/GB-mês**;
- estimativa mensal calculada por script com 730 h/mês: 1 node `t3.small` + 20 GiB gp3 = **USD 16,78**; 2 nodes atuais = **USD 33,57**; 3 nodes fixos = **USD 50,35**; 2× `t3.medium` = **USD 63,94**;
- para Cluster Autoscaler, o terceiro node dinâmico foi estimado em **USD 0,0230/h** enquanto existir, convergindo para **USD 16,78/mês** somente se ficar ativo continuamente.

## De-para dos requisitos oficiais da Fase 3

| Req. | Requisito oficial | Estado | Onde está no repositório | Evidência/lacuna atual |
| --- | --- | --- | --- | --- |
| FR-001 | API Gateway para controle e roteamento | **Atendido H** | `garage-flow-infra-kubernetes/terraform/gateway.tf` | HTTP API, VPC Link, NLB interno, rotas e access log criados. Smoke real: rota customer sem JWT retornou 401; backend alcançado via gateway. Deploy foi manual, não pipeline. |
| FR-002 | Proteger rotas sensíveis com autenticação via CPF | **Parcial** | `garage-flow-auth-lambda/src/garage_flow_auth/authorizer.py`; `garage-flow-infra-kubernetes/terraform/main.tf`; `garage-flow/src/main/kotlin/.../CustomerServiceOrderController.kt` | Rotas customer exigem JWT CUSTOMER e autorização por dono foi validada. Nem todo cenário de token/expiração/inatividade foi validado em AWS; tracking continua protegido por token opaco da OS, por decisão de design. |
| FR-003 | Function valida CPF, consulta cliente e emite JWT | **Atendido H** | `garage-flow-auth-lambda/src/garage_flow_auth/`; `garage-flow-auth-lambda/infra/` | Function e authorizer deployados. Login customer válido retornou 200; JWT tem `sub` UUID e não carrega CPF/documento. CPF inválido e inexistente retornaram 401. |
| FR-004 | Impedir inexistente/inativo, token inválido/expirado e acesso cruzado | **Parcial** | testes em `garage-flow-auth-lambda/tests/`; testes de autorização e controllers em `garage-flow/src/test/` | Em AWS foram comprovados: inexistente/inválido 401, acesso cruzado 404, role errado 403. Inativo e token expirado/secret/issuer/audience inválidos estão cobertos em testes, mas ainda não foram repetidos como prova E2E em homologação. |
| FR-004A | Notificações serverless com eventos + function + email gerenciado | **Atendido H** | RFC-006; `garage-flow-auth-lambda:docs/notifications-design.md`; worker SQS e migration V4 em `garage-flow`; Terraform em `garage-flow-auth-lambda`; IAM/endpoint SQS em `garage-flow-infra-kubernetes` | Validado em homologação em 2026-12-07: outbox 7/7 `PUBLISHED`, function consumiu eventos válidos em ordem, DynamoDB registrou `SENT`, e-mail controlado foi recebido e mensagens inválidas exerceram retry/DLQ. Evidência sanitizada em `docs/operations/notifications.md`. Observação: a caixa Gmail classificou como spam por uso de remetente `@gmail.com` via SES; para produção recomenda-se domínio próprio autenticado. |
| FR-005 | Quatro repositórios separados | **Parcial** | `garage-flow`, `garage-flow-auth-lambda`, `garage-flow-infra-kubernetes`, `garage-flow-infra-database` | Os quatro existem e são públicos. A separação funcional está avançada, mas o repo da aplicação ainda contém `infra/` legado e documentos/manifestos em transição; T038 de limpeza/reorganização não foi concluída. |
| FR-006 | CI/CD funcional em cada repositório | **Parcial** | `.github/workflows/ci.yml` e `branch-policy.yml` nos quatro repos | CI de build/validação existe. Não há CD real nos três repos novos; o workflow do app é legado/monorepo e condicionado a variáveis/runners antigos. O provisionamento/deploy atual foi manual com checkpoints. |
| FR-007 | `main`/`master` protegidas e PR obrigatório | **Atendido H** | workflows `branch-policy`; evidência em `docs/operations/repository-access.md` | API GitHub confirmou em 2026-12-06 proteção de `main` e `develop` nos quatro repos: PR obrigatório, checks `build`/`branch-policy`, enforce admins, sem force push/deletion. Falta apenas teste controlado de push direto, se ainda for exigido. |
| FR-008 | Deploy automático em branches de homologação/produção | **Ausente** | workflows atuais | Não há deploy automático validado em `develop` nem `main` para os quatro escopos. `develop` existe, mas só valida. Produção não foi deployada. |
| FR-009 | README completo por repositório | **Parcial** | `README.md` nos quatro repos | READMEs existem e foram reconciliados localmente com a homologação executada; ainda faltam diagramas específicos, instruções finais, links de API/operação e revisão editorial final. README da aplicação é amplo, mas ainda carrega conteúdo de fases anteriores/monorepo. |
| FR-010 | Dockerfile quando aplicável | **Atendido H** | `garage-flow/Dockerfile` | Dockerfile final usa build x86_64, runtime Alpine pinado por digest, usuário não-root 10001, CA RDS e `apk upgrade`. Imagem final teve scan ECR 0 findings. Infra repos não exigem Dockerfile; Lambda é zip Python. |
| FR-011 | Banco de dados gerenciado | **Atendido H** | `garage-flow-infra-database/terraform/database.tf`; `garage-flow-infra-database/docs/database-bootstrap.md` | RDS PostgreSQL 16 privado, `rds.force_ssl=1`, storage criptografado, deletion protection, backups e secrets criados. Bancos lógicos homologação/produção, roles app/readonly/migrate e grants mínimos aplicados. |
| FR-012 | Cluster Kubernetes com escalabilidade | **Atendido H** | `garage-flow-infra-kubernetes/terraform/platform.tf`; `garage-flow-infra-kubernetes/terraform/cluster-autoscaler.tf`; `garage-flow/k8s/deployment.yaml`, `service.yaml`, `hpa.yaml`; `garage-flow/docs/architecture/hpa-load-validation.md`; ADR-007 | Validação final em 2026-12-07 aprovada: HPA escalou 2→3 por CPU sustentada; a terceira réplica ficou `Pending` apenas até o Cluster Autoscaler criar o terceiro node; a réplica ficou Ready sem intervenção manual; após remover a carga, HPA retornou 3→2 e o node extra foi removido, finalizando em aplicação 2/2 e 2 nodes. Sem OOMKill/restarts ou erros de autorização. |
| FR-013 | Terraform para provisionamento | **Atendido H** | `garage-flow-infra-kubernetes/terraform/`; `garage-flow-infra-database/terraform/`; `garage-flow-auth-lambda/infra/` | Infra real provisionada por Terraform em states separados. Applies foram manuais/checkpointados, não pipeline. |
| FR-014 | Preservar dados e evitar recriação indevida | **Parcial** | guardrails em Terraform, `prevent_destroy`, deletion protection e docs de rollback/bootstrap | A estratégia é greenfield porque a infra antiga já havia sido removida. Applies recentes não destruíram recursos e plataforma final ficou sem changes. Backup/restore real ainda não foi ensaiado; retenção foi reduzida temporariamente para 1 dia por restrição do plano FREE. |
| FR-015 | Integrar Datadog ou equivalente | **Atendido H** | `garage-flow/k8s/datadog/values.yaml`; `garage-flow-infra-kubernetes/terraform/datadog.tf`; `garage-flow/observability/datadog/`; spec 003 | Datadog Agent/Cluster Agent instalados no EKS real em 2026-12-07; admission controller instrumentou o workload; logs, métricas e traces chegaram com unified tags e `kube_cluster_name:garage-flow-shared`. Ressalvas: memória saturada pós-instrumentação e custo recorrente a consolidar. |
| FR-016 | Monitorar latência, CPU/memória K8s, healthchecks, uptime e falhas de OS | **Atendido H com ressalva** | métricas Micrometer/Prometheus; `observability/datadog/`; `docs/operations/observability-validation.md` | Latência HTTP, CPU/memória Kubernetes, HPA e eventos/health operacional passaram a ser coletados no Datadog do EKS real; dashboards/monitores estão alimentados. Ainda não houve novo fluxo de OS nesta validação, então métricas de falha/volume de OS dependem de tráfego de negócio futuro. |
| FR-017 | Logs estruturados JSON com correlação | **Atendido H parcial** | `CorrelationIdFilter` e logging estruturado em `garage-flow/src/main/kotlin/` | Logs da aplicação estão em JSON, contêm correlação e a varredura não encontrou CPF/JWT/secrets. Falta validação cruzada completa de correlação entre API Gateway/Lambda/app e traces. |
| FR-018 | Dashboards de volume diário OS, tempo médio e erros de integração | **Parcial** | `garage-flow/observability/datadog/dashboard-ordens-servico.json` e `dashboard-operacao.json` | Dashboards permanecem codificados/intactos e o dashboard operacional já recebe métricas/logs/traces do EKS. Como a validação foi deliberadamente somente leitura e nenhuma OS foi criada, o volume diário/tempo médio de OS ainda precisa de evidência com fluxo de negócio autorizado. |
| FR-019 | Demonstrar dashboard, logs e traces no vídeo | **Ausente** | — | Sem agente/coleta no EKS e sem vídeo. |
| FR-020 | Diagrama de componentes com nuvem, APIs, banco e monitoramento | **Parcial** | diagramas antigos em `garage-flow/docs/architecture/` | Não existe ainda `phase-3-components.md` cobrindo a arquitetura final implementada. |
| FR-021 | Diagrama de sequência de autenticação e abertura de OS | **Parcial** | `garage-flow/docs/architecture/sequences.md` e threat model | Existem sequências/documentos de apoio, mas falta diagrama final específico do fluxo CPF → Lambda → JWT → API Gateway → abertura de OS. |
| FR-022 | RFCs e ADRs | **Parcial** | `docs/architecture/rfc/003-separacao-repositorios-reprovisionamento.md`; `docs/architecture/adr/005-separacao-multirepo-greenfield.md`; `docs/architecture/adr/007-cluster-autoscaler-capacidade-homologacao.md` | Há templates e decisões importantes documentadas, incluindo separação greenfield e Cluster Autoscaler, mas faltam RFCs/ADRs formais para nuvem, CPF/JWT, ambientes, observabilidade/custos e notificações. |
| FR-023 | Justificativa do banco, modelo relacional, ER e relacionamentos | **Parcial** | migrations, documentos DDD e `docs/ddd/` | Não há documento final em `docs/database/` com justificativa formal e diagrama ER. |
| FR-024 | Vídeo público/não listado até 15 minutos | **Ausente** | somente roteiros da fase 2 em `docs/submission/` | Não há roteiro final da fase 3 nem vídeo. |
| FR-025 | PDF final, links e `soat-architecture` em todos os repos | **Parcial/Externo** | `docs/operations/repository-access.md`; templates de submissão | Convites `write` para `soat-architecture` continuam **pendentes de aceite** nos quatro repos. Não há PDF final nem evidência de envio ao portal. |

## Critérios de sucesso da spec 004

| Critério | Estado | Comentário |
| --- | --- | --- |
| SC-001 — quatro repos acessíveis e pipelines verdes em branches protegidas | **Parcial** | Repositórios públicos e proteções confirmadas; pipelines CI existem. Acesso de `soat-architecture` pendente de aceite e CD/deploy ainda não existe. |
| SC-002 — nenhum plan final propõe destroy/recreate indevido | **Parcial** | Os applies desta trilha não destruíram recursos e a plataforma final convergiu com `No changes`. É preciso repetir/validar plans finais nos repos de banco/plataforma e registrar evidências versionáveis. |
| SC-003 — fluxo completo CPF, abertura de OS e consulta protegida | **Atendido H** | Validado em homologação real: login CPF, JWT customer, criação/consulta de OS, isolamento por dono, tracking, aprovação e início de execução. Abertura de OS foi feita com ADMIN, conforme fluxo do produto. |
| SC-004 — deploys por pipeline, não comandos manuais | **Ausente** | Todo o provisionamento/deploy atual foi manual, embora checkpointado e registrado. Este é um bloqueador central do enunciado. |
| SC-005 — dashboards/logs/traces em vídeo | **Parcial** | Datadog está instalado e validado no EKS, com evidências API de dashboards/logs/traces. O vídeo ainda não foi gravado. |
| SC-006 — documentação suficiente para avaliador | **Parcial** | Existe muita documentação operacional/de decisão; uma reconciliação inicial de tasks/READMEs foi feita na working tree, mas ainda faltam diagramas finais, READMEs finais, roteiro/vídeo/PDF e revisão editorial consistente. |

## Funcionalidade de negócio herdada das fases 1–2

A base de domínio está majoritariamente presente e foi exercida em homologação:

- customers, vehicles, catalog services, inventory items e administrators;
- service orders com seis estados;
- quotations/versionamento/aprovação/rejeição;
- tracking por token opaco;
- autorização customer por dono;
- métricas de domínio e endpoint de tempo médio;
- testes automatizados extensos das specs 001–003.

Evidência operacional desta sessão:

- criação de customers/vehicles/catalogo/OS retornou 201;
- fluxo da OS avançou por diagnóstico, solicitação de aprovação, aprovação customer e início de execução;
- consultas customer/admin respeitaram papel e dono.

Ressalvas:

1. Nem todo fluxo até finish/delivery, estoque e reparos adicionais foi reexecutado nesta homologação.
2. O tratamento de erro para tracking sem token produz 500, o que contradiz o requisito herdado de respostas consistentes/acionáveis.
3. Notificações ainda usam desenho antigo de outbox/SMTP e não o desenho serverless exigido.

## De-para de presença no repositório por grande área

| Área | Está no repo? | Está deployado/validado em AWS? | Observação |
| --- | --- | --- | --- |
| Aplicação Kotlin/Spring Boot | Sim | Sim | Imagem final em ECR, deploy EKS real, 2/2 prontos. |
| Dockerfile endurecido | Sim | Sim | Working tree local; precisa commit/PR. |
| Manifests Kubernetes endurecidos | Sim | Sim | Working tree local; precisa commit/PR. |
| Terraform plataforma/EKS/API Gateway/Pod Identity | Sim | Sim | Working tree local; precisa commit/PR. |
| Terraform RDS/secrets | Sim | Sim | Working tree local; precisa commit/PR. |
| Lambda auth + authorizer + testes | Sim | Sim | Working tree pode estar parcialmente sincronizada; precisa revisão de diffs e PR. |
| CI de validação | Sim | Não aplicável | Existe nos quatro repos. |
| CD automático homolog/prod | **Não** | **Não** | Bloqueador. |
| Notificações serverless | Parcial | **Não** | Código/Terraform em PRs de revisão; continua bloqueador até merge, apply/deploy e validação E2E. |
| Datadog em EKS/AWS | Sim | **Sim** | Coleta real validada em 2026-12-07; ressalvas de memória/custo documentadas. |
| Diagramas/documentação final | Parcial | Não aplicável | Faltam artefatos formais da fase 3. |
| Vídeo/PDF/portal | **Não** | Não aplicável | Depende de concluir lacunas técnicas. |

## Lacunas priorizadas para a próxima sessão

### P0 — corrigir antes de declarar pronto para vídeo

1. **Finalizar evidências versionáveis da homologação** com revisão editorial dos documentos antigos que ainda mencionam working tree/PRs já resolvidos. A capacidade da ADR-007 já foi aplicada/instalada/validada em 2026-12-07 e não é mais lacuna.
2. **Concluir os PRs/documentação operacional abertos** nos quatro repos, preservando guardrails e separação de escopo.

### P1 — bloqueadores centrais do enunciado

5. **Concluir e validar notificações serverless**:
   - revisar/mergear os três PRs de implementação;
   - aplicar infraestrutura opt-in somente após checkpoint;
   - verificar identidades SES sandbox;
   - executar validação E2E e cenário DLQ em homologação.
6. **Implementar CD real por ambiente nos quatro repos**:
   - plan em PR;
   - deploy homologação em `develop`;
   - deploy produção em `main`;
   - environments/approvals/secrets GitHub;
   - validar uma mudança pequena e reversível por pipeline.
7. **Concluir reorganização dos repositórios** removendo/aposentando infra legada do repo da aplicação sem quebrar referências.

### P1 — observabilidade

8. **Datadog no EKS real — etapa principal concluída em 2026-12-07**:
   - agente/admission controller, métricas de cluster, logs, traces e dashboards/monitores alimentados foram validados;
   - restam tratar o alerta real de memória/capacidade, reconsultar p95 após a janela móvel e consolidar custos/cardinalidade recorrentes.
9. **Validar correlação end-to-end** e sanidade de logs em app, Lambda, authorizer e API Gateway.

### P2 — documentação/entrega

10. Criar diagramas finais de componentes e sequência.
11. Completar RFCs/ADRs e justificativa/ER do banco.
12. Atualizar READMEs finais dos quatro repos.
13. Atualizar OpenAPI/Postman da fase 3.
14. Criar roteiro, gravar vídeo e gerar PDF final.
15. Confirmar aceite de `soat-architecture`; se o convite expirar/não for aceito, reenviar ou documentar bloqueio externo.
16. Revisar backup/restore, SPOFs, custos e estratégia de teardown/reprovisionamento.

## Guardrail recomendado para a próxima sessão

Faz sentido seguir com guardrail estrito, porque a próxima etapa mistura ações de código, GitHub, IAM, deploy e possíveis recursos novos de mensageria/observabilidade.

Sequência recomendada:

1. **Somente leitura/reconciliação**: confirmar diffs locais e decidir o que será commitado em cada repo.
2. **Checkpoint GitHub**: commits/PRs pequenos por escopo; nada de push direto em `main`/`develop`.
3. **Checkpoint código**: correção do tracking 4xx + testes.
4. **HPA/capacidade concluído em homologação**: ADR-007 implementada e validada; futuras mudanças de envelope/runners exigem nova decisão documentada.
5. **Checkpoint notificações**: desenho e IAM/Terraform antes de criar fila/DLQ/function/SES.
6. **Checkpoint CI/CD**: primeiro permissões/OIDC/environments, depois pipelines; validar com mudança reversível.
7. **Checkpoint Datadog**: agente/configuração/custos antes de instalar.
8. **Checkpoint vídeo/PDF**: somente depois de fluxos e observabilidade válidos.
9. **Teardown/destroy continua proibido** até checkpoint destrutivo explícito.

## Conclusão

O projeto está **substancialmente implementado e agora possui uma homologação AWS real funcionando**, mas ainda **não está completo conforme o enunciado da Fase 3**. O caminho mais seguro é tratar a próxima sessão como fechamento de conformidade: primeiro versionar e corrigir o que já foi provado, depois implementar as lacunas bloqueadoras — notificações serverless, CI/CD e observabilidade EKS/Datadog — e só então gravar vídeo/PDF final.
