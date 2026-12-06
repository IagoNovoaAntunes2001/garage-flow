# Handoff de implementação — fase 3 corporativa do Garage Flow

## Reconciliação posterior — 2026-12-06

As seções datadas de 2026-12-04 abaixo são cronológicas e contêm afirmações hoje superadas. Depois delas, a homologação temporária executou RDS/segredos/TLS, function/authorizer, rotas públicas/protegidas e workload Kubernetes; o fluxo E2E principal foi validado. A fonte operacional atual é `docs/operations/phase-3-requirements-de-para.md`, complementada por `docs/operations/phase-3-homologation-completion-handoff.md`.

Nesta preparação local de versionamento, `specs/004-fase-3-corporativa/tasks.md` foi reconciliado somente com fatos comprovados e passou a registrar **81 tasks, 35 concluídas, 46 abertas**. Nada nesta atualização autoriza apply, deploy, push, PR, produção ou teardown.

## Atualizacao local posterior — 2026-12-04

**Checkpoint de leitura subsequente:** o responsavel escolheu o project
atualmente conectado (diferente do original da fase 2) para o Garage Flow.
O plano foi confirmado como FREE/ACTIVE; spend limit nao se aplica no
plano FREE. A configuracao local sugere `us-east-2`, mas **nao confirma**
a selected Region. O inventario limitado ao Garage Flow nessa Region
candidata nao encontrou recursos. Detalhes sanitizados em
`docs/operations/phase-3-aws-readonly-checkpoint.md`. Nenhuma permissao,
recurso ou billing foi alterado. A selected Region ainda exige confirmacao
em AWS Settings antes de estimativa regional, plan autenticado ou apply.
O responsavel pediu a Region usada pelo DossiVerde e uma demonstracao
temporaria seguida de retirada com checkpoint posterior; os Terraform
locais do DossiVerde tambem indicam `us-east-2` (sem qualquer alteracao
nesse projeto). A estimativa **condicional** para essa Region esta em
`docs/operations/phase-3-temporary-demo-plan.md`; nao habilita recursos.

Esta secao registra trabalho local **apos** o snapshot abaixo. Nenhuma
acao de escrita AWS/Datadog/GitHub, plan cloud, apply, deploy ou publicacao
foi realizada; os diffs anteriores foram preservados. O estado da spec
004 segue **81 tasks, 26 concluidas, 55 abertas**; T021/T022,
T030/T031/T034/T035/T041/T042/T045/T046 e T028 continuam parciais.

- Desenho local inicial das roles de deploy por repositorio documentado em `docs/operations/phase-3-deploy-roles-design.md`; root local `garage-flow-infra-kubernetes:bootstrap/deploy-access` preparado e validado offline para platform/database/auth-homologacao. Roles manuais iniciais de platform/database/auth-homologacao foram criadas somente com acesso as proprias state keys e migradas para backend remoto; producao segue desativada. Elas ainda nao provisionam servicos, e o primeiro plan autenticado de plataforma continua bloqueado por checkpoint IAM.
- `garage-flow-infra-kubernetes/bootstrap/`: backend em dois estados
  separados. Apos checkpoint especifico e confirmacao de `us-east-2`, a role
  dedicada `garage-flow-state-backend-deployer` e sua inline policy foram
  criadas com escopo restrito aos buckets/chaves de bootstrap; verificacao
  confirmou trust exato, sem `iam:PassRole`, sem delete de bucket/state e
  assume-role bem-sucedido. Depois de checkpoints separados, os buckets de
  state/access logs foram criados e configurados em `us-east-2`; verificacao
  confirmou versionamento, SSE-S3, bloqueio publico, TLS, ownership enforced,
  logging e retencao de 30 dias. Houve uma falha parcial inicial documentada,
  sem cleanup automatico; foi corrigida com permissoes read-only adicionais e
  untaint local com backup. **Os states de bootstrap foram migrados para o backend remoto**;
  backups locais pre-migracao permanecem fora do Git e nao sao a fonte de
  verdade. Detalhes em
  `garage-flow-infra-kubernetes:docs/state-backend-bootstrap.md`.
- `garage-flow-infra-kubernetes`: Terraform opt-in desativado
  (`enable_platform=false`) prepara VPC/EKS/ECR, endpoint privado do Secrets
  Manager, API Gateway/NLB/VPC Link e stage. A segunda passagem
  (`enable_gateway_routes`, `enable_customer_login_route`) importa somente
  ARNs do state da function, protege ADMIN/CUSTOMER com authorizer por rota,
  deixa tracking/aprovacao no `$default` e limita login globalmente por
  rota (nao por IP). Falta Pod Identity, isolamento por namespace, runners,
  Karpenter, plan real e validacao na cloud.
- `garage-flow-infra-database`: Terraform opt-in desativado
  (`enable_database=false`) prepara RDS privado PostgreSQL 16 com TLS
  obrigatorio, backups, `prevent_destroy`, SG de nodes e containers de
  secrets por ambiente. Grupos/roles SQL, bancos logicos, grants read-only
  e valores dos segredos **nao** existem ainda; consultar
  `garage-flow-infra-database/docs/database-bootstrap.md`.
- `garage-flow-auth-lambda`: novo authorizer route-scoped ADMIN/CUSTOMER,
  zip e role separados; o login agora exige CA bundle do RDS para TLS
  verificado e ha ingress 443 no endpoint privado. O bundle oficial foi
  obtido e empacotado com hash fixado localmente; falta testar a conexao
  com o RDS real. Nao ativar function sem validar artefato/segredos.
- Contratos reconciliados em `docs/architecture/phase-3-repo-contracts.md`;
  nomes de environments/secrets/state sem valores em
  `docs/operations/phase-3-environment-contract.md`, rollback local em
  `docs/operations/phase-3-rollback.md`. O gateway/router legado no
  monorepo permanece apenas como referencia ate T038.
- Plan offline desligado, `terraform validate` e testes locais verificam
  sintaxe/comportamento local, **nao** garantem plan seguro em state real.
  Primeiro checkpoint externo continua sendo login/inspecao somente leitura
  do project AWS selecionado, mediante confirmacao objetiva separada,
  apos conferir owner/plano/spend limit/selected Region em AWS Settings.

**Data da atualização:** 2026-12-04, após autorização geral para validação cloud
**Workspace autorizado principal:** `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow`
**Workspaces irmãos autorizados:**

- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-auth-lambda`
- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-infra-kubernetes`
- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-infra-database`

**Escopo:** continuar a spec `004-fase-3-corporativa`, incluindo reprovisionamento AWS somente após checkpoint explícito.

**Handoff operacional atualizado para concluir homologação temporária (pontos 1–5):** `docs/operations/phase-3-homologation-completion-handoff.md`. Esse documento registra a plataforma já provisionada, as lições IAM das falhas parciais e a sequência obrigatória de checkpoints para RDS/segredos, Lambda, rotas, workload EKS e validação end-to-end.

**Autorização recebida em 2026-12-04:** o responsável autoriza usar a cloud para validar a fase inteira. Esta autorização remove a dúvida sobre a intenção de avançar, **não** aprova antecipadamente login, acesso ao projeto AWS, criação/alteração de recursos, gasto específico, `terraform apply/destroy`, deploy, operações GitHub ou publicação. Não houve ação AWS ou Datadog real nesta atualização. Para cada ação externa, usar o checkpoint específico abaixo.

> **Regra permanente de checkpoint:** a aceitação de custos AWS/Datadog não elimina confirmação antes de login AWS, criação de projeto, alteração de billing/spend limit, `terraform apply/destroy`, deploy, alteração de proteções/colaboradores, push/PR/merge ou publicação de vídeo. Antes de cada ação externa, apresentar plano/custo/risco e aguardar confirmação objetiva.

## 1. Estado verificado e trabalho local pendente de publicação

O baseline integrado anteriormente estava em `develop`, sincronizado com `origin/develop`. **Agora há alterações locais não publicadas em três repositórios**; não houve push/PR/merge nesta etapa. A verificação atual foi apenas `git status` local (sem `git fetch`):

- `garage-flow`: branch `docs/fase3-handoff-2026-12-04`, com alterações no handoff, `tasks.md`, contratos e threat model, e novo `docs/security/customer-token-migration.md`;
- `garage-flow-auth-lambda`: `develop`, com README e Terraform da function alterados;
- `garage-flow-infra-kubernetes`: `develop`, com README e Terraform da rota alterados;
- `garage-flow-infra-database`: `develop`, sem alterações locais.

Antes de publicar, revisar os diffs em cada repo e propor branches/PRs independentes; push, abertura de PR e merge requerem checkpoints próprios. Não remover mudanças locais nem fazer reset para "voltar" ao baseline.

### Repositório principal `garage-flow`

PRs recentes integradas em `develop`:

- **#35** — observabilidade/Datadog da spec 003;
- **#36** — reconciliação greenfield da fase corporativa;
- **#37** — evidências de governança dos repositórios;
- **#38** — convenção central de tags e evidências de autenticação CPF;
- **#39** — autorização de ordens do cliente por dono.

Merge atual relevante: `78dd728` — `Merge pull request #39 from IagoNovoaAntunes2001/feature/fase3-customer-owner-auth`.

### Repositório `garage-flow-auth-lambda`

- PR #1 integrou skeleton inicial.
- **PR #2** integrou autenticação local de cliente por CPF, merge `2f84794`.
- **PR #3** integrou defaults da convenção de tags, merge `e7b893b`.

### Repositórios de infraestrutura

- `garage-flow-infra-database`: PR #1 integrou skeleton; PR #2 integrou tags, merge `5791cc4`.
- `garage-flow-infra-kubernetes`: PR #1 integrou skeleton; PR #2 integrou tags, merge `1d3b59f`.

### Governança GitHub

- `main` e `develop` estão protegidas nos três novos repositórios, espelhando o modelo do principal:
  - checks obrigatórios `build` e `branch-policy`;
  - strict status checks;
  - enforce admins;
  - sem force push;
  - sem branch deletion;
  - revisão de PR configurada, atualmente com zero aprovações obrigatórias.
- `soat-architecture` recebeu convites com permissão `push`/`write`, mas **não há confirmação de aceite**. Continuar tratando como pendente até evidência explícita em `docs/operations/repository-access.md`.

## 2. Estado da spec 004

Contagem local atual: **81 tasks totais, 26 concluídas, 55 abertas**. Apenas T025 mudou de aberto para concluído nesta etapa.

Concluídas recentemente:

- T013 — convenção única de tags/nomes;
- T014–T020 — contrato, validação CPF, lookup, acesso mínimo, JWT e testes da function;
- T023 — validação CUSTOMER na camada da aplicação;
- T024 — autorização por dono;
- T026 — testes de acesso autenticado, acesso cruzado, token expirado/inválido e regressão ADMIN;
- T025 — matriz de coexistência/migração do token opaco de acompanhamento/aprovação e JWT CUSTOMER;
- T029 — inventário documental greenfield inicial dos repositórios de infraestrutura.

Não marcar como concluídas apenas porque há código local ou testes locais:

- T021/T022 — Terraform **opt-in** existe e foi validado localmente, mas está desativado por padrão; não há plan cloud, infraestrutura-base ou deploy;
- T027 — validação em homologação não ocorreu;
- T028 — threat model foi atualizado parcialmente, mas ainda falta evidência cloud e decisão final dos riscos;
- T054–T058 — observabilidade ainda não foi validada em EKS/AWS real.

## 3. Implementações já validadas

### Autenticação CPF na function

Em `garage-flow-auth-lambda`:

- validação estrita de CPF antes de qualquer dependência externa;
- lookup read-only parametrizado por documento normalizado;
- clientes inexistentes/inativos/CPF inválido recebem rejeição genérica anti-enumeração;
- JWT CUSTOMER HS256 com `sub` igual ao UUID técnico do cliente, sem CPF;
- issuer/audience próprios, TTL curto e validação de claims;
- wiring lazy para Secrets Manager/PostgreSQL;
- empacotamento zip incluindo `pg8000`;
- 16 testes unitários passaram localmente antes da publicação;
- nenhum acesso real a AWS/banco foi executado.

### Autorização por dono na aplicação

Em `garage-flow`:

- `JwtService` agora valida separadamente tokens ADMIN e CUSTOMER;
- CUSTOMER exige secret próprio configurável, issuer, audience, role `CUSTOMER` e `sub` UUID;
- novas rotas:
  - `GET /api/v1/customer/service-orders`
  - `GET /api/v1/customer/service-orders/{serviceOrderId}`
- consulta/detalhe filtram pelo UUID do cliente no subject;
- acesso cruzado retorna 404 sem confirmar existência;
- snapshot OpenAPI atualizado em `docs/api/openapi.json`;
- suíte completa `./gradlew test` passou localmente antes do merge da PR #39.

Configuração nova da aplicação:

- `JWT_CUSTOMER_ISSUER`, default `garage-flow-customer`;
- `JWT_CUSTOMER_AUDIENCE`, default `garage-flow-api`;
- `JWT_CUSTOMER_SECRET`, sem default e fail-closed quando ausente.

Isso ainda precisa ser refletido em Secrets Manager/Kubernetes/Terraform na implementação cloud.

### Preparação local desde o último merge

- `docs/security/customer-token-migration.md` define que links legados com `X-Service-Order-Token` permanecem válidos até expiração/revogação; JWT CUSTOMER protege as novas consultas por dono, sem substituir token ADMIN ou virar exigência retroativa para links existentes;
- `docs/security/cpf-auth-threat-model.md` agora distingue evidência local de riscos pendentes: CPF não é fator forte, JWT não tem revogação individual e desativar cliente não revoga token já emitido;
- `garage-flow-auth-lambda:infra/` prepara function Python 3.12, zip verificado, role, logs (14 dias), SGs, segredo JWT CUSTOMER e credencial read-only **por ARN**; `enable_customer_auth=false` por padrão;
- `garage-flow-infra-kubernetes:terraform/` prepara integração Lambda proxy HTTP API 2.0, rota pública explícita e permissão de invoke restrita; `enable_customer_login_route=false` por padrão e `terraform_remote_state` somente é lido ao ativar;
- testes da function (16), lint, verificação do zip, `terraform fmt/validate` e plans **offline** dos dois repos passaram. Os plans desligados mostraram apenas outputs de tags, não recursos cloud nem ausência de mudanças destrutivas em state real.

Pendências de segurança antes de ativar: plataforma deve criar endpoint privado de Secrets Manager com DNS/SG ingress 443, banco privado com usuário realmente read-only, validação TLS para PostgreSQL, rate limit por rota e logs sanitizados no gateway, segredos/variáveis Kubernetes e Lambda authorizer atualizado para CUSTOMER por rota. O authorizer legado ainda aceita somente ADMIN.

### Convenção de tags

Documento central: `docs/architecture/phase-3-tagging.md`.

Valores aprovados:

- `project=garage-flow`
- `env=homologacao|producao|shared`
- `owner=garage-flow-team`
- `cost-center=fiap-soat`
- `service` conforme repositório/componente

Não colocar CPF, segredo, token, e-mail de alerta ou dado sensível em tags/nomes/logs.

## 4. Decisão AWS/Terraform

A estratégia formal é **greenfield reprovisioning**, não migração/`state mv`.

Evidências e documentos:

- `docs/operations/terraform-state-backup-inventory.md`
- `docs/architecture/rfc/003-separacao-repositorios-reprovisionamento.md`
- `docs/architecture/adr/005-separacao-multirepo-greenfield.md`
- `infra/README.md`

Fatos verificados:

- `~/.garage-flow-state-backups` existe, mas estava vazio;
- não houve leitura bem-sucedida do bucket/state antigo pela identidade atual;
- nenhum state antigo foi baixado;
- não foram encontrados recursos Garage Flow EKS/RDS/EC2/ECR utilizáveis na leitura anterior em `us-east-2`;
- recursos DossiVerde existentes foram apenas identificados e não devem ser tocados.

Antes de qualquer ação AWS:

1. Confirmar no AWS Settings o projeto, owner, plano FREE/PAID, spend limit e a **selected Region**. Não assumir `us-east-2` sem confirmação atual.
2. Se o plano for FREE/PAID, verificar a lista de serviços suportados antes de propor EKS/RDS/API Gateway/Lambda.
3. Montar estimativa com preços atuais da selected Region; não inventar números.
4. Confirmar backend/state keys por repositório/ambiente e ownership de recursos compartilhados.
5. Confirmar se homologação/produção continuarão compartilhando RDS/EKS físicos, com isolamento lógico demonstrável.
6. Apresentar checkpoint com custo/risco/rollback antes de login, apply ou criação de qualquer recurso.

## 5. Próxima ordem recomendada

### Sem custo AWS e sem ações externas

1. Revisar/coordenar os três diffs locais e suas dependências cruzadas. T025 está concluída; T021/T022 e T028 continuam abertas. Conferir a matriz de rotas em `docs/security/customer-token-migration.md` e os outputs reais versus planejados em `docs/architecture/phase-3-repo-contracts.md`.
2. **T034/T035 e T030/T031**: preparar localmente Terraform separado da fundação (VPC, EKS, ECR, API Gateway/stage, NLB e endpoint privado do Secrets Manager) e do banco (RDS privado, credenciais de aplicação e read-only, SGs, backup); não duplicar recursos do monorepo entre states. O state de plataforma precisa existir antes do banco/function; a rota opt-in do gateway só pode ser ativada **depois** da function, em segunda passagem pelo state da plataforma.
3. **T021/T022/T045/T046**: fechar contratos de rede/outputs e IAM, garantir TLS do driver ao RDS, ingress do endpoint privado, rate limit e acesso sanitizado no stage, autorização CUSTOMER por rota no authorizer (hoje apenas ADMIN), preservando tracking/aprovação legados. Testar essas mudanças localmente; não ligar flags para produzir plan cloud por acidente.
4. **T041/T042 e T028 parcial**: listar nomes e responsáveis por variáveis/secrets/environments (sem valores), documentar rollback/restore e riscos finais conhecidos; manter T028 aberta até evidência de homologação. Para publicar os diffs locais, apresentar plano e aguardar aprovação distinta para push/PR/merge.

### Checkpoint antes de cloud paga

5. Confirmar em AWS Settings > View all projects > Overview > Additional Info > Region o projeto, owner e **selected Region**; em AWS Settings > Billing confirmar plano FREE/PAID e spend limit. Verificar suporte dos serviços ao plano, estimar preços atuais para a selected Region e Datadog, propor budget/alerta e ordem de desligamento. `us-east-2` nos testes offline **não** comprova a selected Region.
6. Definir bucket/key únicos de backend/state por repo/ambiente, compartilhamento físico EKS/RDS e isolamento lógico; verificar inventário/backup, IAM de leitura do state (leitura de `terraform_remote_state` concede acesso ao objeto inteiro) e plans revisáveis sem destroy/recreate inesperado. Não afirmar segurança de plan só com `terraform validate` offline.
7. Apresentar plano/custo/risco/rollback específico e aguardar autorização **antes do login AWS**, de cada apply, deploy ou alteração externa. Ordem proposta, condicionada a aprovação em cada etapa: plataforma (fundação) → banco → function → plataforma (rota) → aplicação em homologação. Só depois validar T027/T028 e avançar para produção.

### Mapa de fechamento das lacunas (55 tasks abertas)

| Gate e dependência | O que falta implementar/validar | Evidência para aceite |
| --- | --- | --- |
| G0 — trabalho local e publicação independente | Revisar os diffs locais dos três repos, T030/T034 (skeletons ainda abertos), T031/T035 (extração sem duplicação), T041/T042 (nomes dos environments/secrets e rollback). T011 (aceite de `soat-architecture`) e T043 (teste controlado de bloqueio de push direto) dependem de checkpoint GitHub posterior. | `git diff` revisado por repo, testes/fmt/validate, lista de variáveis sem valores; PRs/checks e aceite de colaborador somente após checkpoints separados de GitHub. Não fazer push automático para "destravar" cloud. |
| G1 — projeto AWS/finanças e backend antes do primeiro plan real | Confirmar projeto, owner, plano FREE/PAID, spend limit e selected Region no AWS Settings; checar serviços suportados no plano e inventário Garage Flow sem tocar DossiVerde. Estimar custo atual por serviço (EKS/nodes, NAT, endpoints privados, RDS/backup, NLB/API Gateway, Lambda/SQS/SES, logs, ECR, Datadog), explicitar premissas de horas/uso e budget/alerta. Definir state bucket, keys e locking por repo/ambiente com dono único para EKS/RDS compartilhados. | Identidade/projeto/região e plano confirmados sem segredos no documento; estimativa com fonte, unidade, premissas e faixa; plano de desligamento, backend/state e snapshot/inventário anteriores ao primeiro apply. Login, consultas com cobrança e criação de backend requerem checkpoints próprios. |
| G2 — fundação e banco antes da function | T031/T032/T034–T036/T045/T048–T051: provisionar primeiro rede, EKS/ECR/API Gateway/NLB/VPC Link e endpoint privado de Secrets Manager (SG ingress 443/DNS privado); depois RDS privado, usuários/segredos separados e acesso read-only de verdade (inclusive grants SQL), SGs, backup/restore, retenção, isolamento lógico homolog/prod. Revisar capacidade e single points of failure sem fingir alta disponibilidade. | Plans por state com endereços únicos e revisão de create/update/destroy, sem recriação inesperada; outputs de rede/banco reais, RDS não público, evidência de conexão privada e negação de escrita da credencial read-only; plan subsequente estável. Cada apply, backend e custo recorrente tem aceite próprio. |
| G3 — login e autorização em homologação | T021/T022/T027/T028/T046/T052: validar TLS no driver PostgreSQL, pacote zip e role da function; aplicar function só após G2; em segunda passagem ativar rota pública do gateway com throttle/logs sem corpo/headers sensíveis e permissão invoke restrita. Atualizar Lambda authorizer para CUSTOMER por rota, mantendo ADMIN e links legados por token opaco; configurar `JWT_CUSTOMER_SECRET` no workload sem plaintext em Terraform/state/manifests. | Endpoint real: CPF válido/ativo recebe JWT sem CPF; inválido/inexistente/inativo têm resposta genérica; token expirado/inválido é rejeitado; consulta só do dono, 404 no acesso cruzado; regressões ADMIN, tracking/aprovação e abertura de OS; logs/traces sem CPF/token; threat model final com riscos residuais. Somente evidência de AWS/EKS real encerra T027/T028. |
| G4 — CI/CD e entrega por ambiente | T033/T037–T044/T052: pipelines por repo com plan em PR, environments `homologacao`/`producao` e aprovadores, deploys com credenciais temporárias, smoke tests e rollback. Remover Terraform legado do monorepo apenas após states novos estáveis (T038). Produção só após homologação e checkpoint dedicado. | Checks independentes, deploy de mudança pequena e reversível em cada repo, isolamento lógico evidenciado, plans pós-apply sem destroy/recreate; nenhum pipeline ativa apply/produção apenas por merge antes de revisão e autorização da configuração. |
| G5 — notificações e observabilidade real | T075–T081: outbox → fila/barramento → function → email gerenciado, retries/DLQ/idempotência, teste de falha e rollback sem perder evento. T054–T058: Datadog Agent no EKS real, logs/traces/métricas, dashboard/alerta e cenário de carga seguro; medir cardinalidade e custo, sem CPF. | Email de teste efetivamente recebido, DLQ/reprocessamento demonstrados, monitor/alerta acionado em teste controlado e dados observados no EKS real; evidências kind apenas como validação local. |
| G6 — produção/documentação/encerramento | T044 e T059–T074: diagramas, ADRs/RFCs, modelo ER, READMEs, OpenAPI/Postman, vídeo/PDF, acesso `soat-architecture`, custos reais e decisão documentada de reter/desligar recursos. | Links/evidências verificáveis nos quatro repos, vídeo/PDF somente após aprovação, custo acumulado e runbook de reaprovisionamento; antes de desligar, snapshot + plan/ordem de remoção e confirmação específica, nunca destroy automático. |

**Ordem operacional:** G0 local (publicação GitHub somente após checkpoint) → checkpoint G1 (login/leitura) → checkpoint de backend e plans reais → G2 (plataforma e banco, com aceite por apply) → G3 (function, rota, aplicação em homologação) → G4/G5 → produção/documentação G6. Os gates não são uma autorização cumulativa: um `sim` para login não autoriza criação, deploy nem remoção. Não marcar uma task concluída apenas por existir código, `validate` offline ou evidência kind.

**Primeiro checkpoint a solicitar depois deste handoff:** login e inspeção **somente leitura** do projeto AWS selecionado para confirmar identidade, selected Region, plano FREE/PAID, spend limit, suporte a serviços e inventário limitado ao Garage Flow; não criar projeto, orçamento, backend ou recurso, nem rodar `terraform plan` com credenciais nesta etapa. Custo de recursos novos: zero; consultas de billing/pricing podem ter cobrança por chamada, a verificar antes de executá-las. Risco: acessar o projeto errado ou expor dados de faturamento/state; mitigar conferindo identidade/escopo e não imprimir identificadores/segredos. Rollback: encerrar a sessão, sem recursos novos a remover. Se faltarem região/plano/spend limit, parar e pedir confirmação via AWS Settings, sem assumir `us-east-2`. Somente depois dessa leitura preparar estimativa numérica e pedir o próximo checkpoint.

## 6. Ondas restantes

### Onda 3 — Fundação AWS paga

Tarefas T029–T039, T045–T052.

- backend/state separado por repo/ambiente;
- RDS privado, secrets, SGs mínimos, backup/retenção;
- EKS/ECR/API Gateway/NLB/VPC Link/roles/pipelines;
- validar plans sem destroy/recreate inesperado;
- checkpoints antes de cada apply, ampliação de capacidade, produção ou destroy.

### Onda 4 — Deploy e autenticação em homologação

Tarefas T021–T028, T039, T052.

- publicar imagem no ECR e implantar homologação;
- implantar Lambda/auth endpoint;
- evoluir authorizer do gateway para aceitar CUSTOMER por rota;
- validar CPF válido/inválido/inexistente/inativo, expiração, acesso cruzado e regressão ADMIN;
- validar abertura de OS end-to-end e logs sem CPF completo.

### Onda 5 — Notificações serverless

Tarefas T075–T081.

- fila/barramento, DLQ, permissões mínimas, serviço de email gerenciado;
- aplicação publicando eventos com confiabilidade;
- consumidor serverless/templates;
- falha/DLQ/reprocessamento/rollback/custos.

### Onda 6 — Observabilidade corporativa real

Tarefas T054–T058.

- instalar Datadog Agent/Cluster Agent no EKS real;
- métricas/logs/traces/dashboards/alertas com `env=homologacao` real;
- pelo menos um cenário controlado seguro de HPA/CPU/memória/restart;
- custo/cardinalidade, ausência de dados sensíveis e performance;
- nunca apresentar evidência kind como evidência EKS.

### Onda 7 — Produção e entrega

Tarefas T044, T059–T074.

- produção somente depois de homologação estável;
- validar deploy automático com mudança pequena/reversível por repositório;
- confirmar `soat-architecture` novamente;
- diagramas, RFCs, ADRs, ER, READMEs, OpenAPI/Postman, vídeo e PDF;
- retrospectiva AWS+Datadog e decisão explícita de desligamento/retenção.

## 7. Guardrails permanentes

- Não usar nem apagar `/Users/yasminramosnovoa/IdeaProjects/tech-challenge`.
- Não usar, parar ou apagar containers legados `tech-challenge-*` sem autorização.
- Não remover cluster kind `garage-flow-obs` nem sink `mailpit-t039` sem confirmação.
- Não fazer force push, reset destrutivo, `git clean` ou remoção de trabalho alheio.
- Não alterar recursos DossiVerde/Datadog fora do escopo `Garage Flow —`/`project:garage-flow`.
- Não imprimir nem persistir secrets, tokens, CPF completo, destinatário de alerta ou state sensível.
- Não criar/alterar AWS sem confirmação do projeto/região/plano/spend limit e aprovação do plano imediato.
- Não executar `terraform destroy` ou deletar recursos sem snapshot/plan revisado e autorização explícita.
- Não representar validação kind como validação EKS/AWS.
- Para AWS, usar a terminologia “project” e “selected Region”; todos os recursos regionais devem ficar na selected Region confirmada no AWS Settings.

## 8. Custos e controles mínimos

Principais geradores esperados:

- EKS control plane e nodes EC2;
- NAT Gateway/tráfego;
- RDS PostgreSQL/storage/backup;
- API Gateway/NLB/ECR;
- Lambda/SQS/SNS/EventBridge/SES;
- Datadog hosts, métricas, logs, traces e indexing;
- runners/CI se houver infra dedicada ou minutos pagos.

Controles obrigatórios:

1. confirmar spend limit no AWS Settings;
2. criar/verificar budget/alerta no Billing Console quando permitido;
3. usar menor capacidade demonstrativa;
4. evitar produção permanentemente ligada se não for necessária;
5. registrar custo acumulado diariamente durante implementação paga;
6. preservar evidências antes de desligar;
7. desligar por ordem segura, com aprovação, e documentar reaprovisionamento.

## 9. Critérios de pronto

- Quatro repositórios públicos com branches protegidas, checks independentes e `soat-architecture` confirmado.
- Pipelines CI/CD independentes: `develop` → homologação, `main` → produção.
- Terraform separado por repositório, sem state duplicado e sem destroy/recreate inesperado.
- RDS/EKS/API Gateway/Lambda reproduzíveis e demonstráveis.
- Login por CPF funcionando com JWT e autorização por dono.
- Notificações serverless com DLQ/rollback documentado.
- Observabilidade validada no EKS real.
- Documentação, diagramas, RFCs, ADRs, ER, READMEs, OpenAPI/Postman, vídeo e PDF completos.
- Evidência final de custos e decisão explícita de desligamento/retenção.

## 10. Prompt sugerido para a próxima sessão

```text
Estamos continuando o Garage Flow para implementar a fase 3 corporativa.

Trabalhe nos workspaces autorizados:
- /Users/yasminramosnovoa/AndroidStudioProjects/garage-flow
- /Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-auth-lambda
- /Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-infra-kubernetes
- /Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-infra-database

Leia primeiro `docs/development/phase-3-corporate-implementation-handoff.md`,
depois `specs/004-fase-3-corporativa/tasks.md`, `plan.md`, `repo-inventory.md`,
`gap-analysis.md`, `docs/architecture/phase-3-repo-contracts.md`,
`docs/security/cpf-auth-threat-model.md` e
`docs/security/customer-token-migration.md`. Confira git status em cada repo:
garage-flow esta na branch documental local, auth-lambda e infra-kubernetes
possuem Terraform/README alterados em develop, e infra-database esta limpo.
Preserve os diffs nao publicados; nao assuma que estao no remoto.

Não use o clone antigo `/Users/yasminramosnovoa/IdeaProjects/tech-challenge`.
Não faça force push, não apague trabalho alheio, não toque recursos DossiVerde
e não represente validação kind como validação EKS/AWS.

Aceito custos AWS/Datadog para concluir a fase, mas antes de cada ação externa
com custo ou efeito real — login AWS, terraform apply/destroy, criação/alteração
de recursos, proteções de repositório, convites, pushes/PRs/merges, deploys ou
publicação — apresente plano/custo/risco e aguarde confirmação explícita.
Em 2026-12-04 autorizei o uso da cloud para validar toda a fase, mas essa
autorização geral NÃO dispensa cada checkpoint específico acima.

Estado local: 81 tasks, 26 concluidas, 55 abertas. T025 foi concluida em
documento; T028 recebeu atualizacao parcial; T021/T022 possuem Terraform opt-in
desativado e validado apenas offline. Os 16 testes da function, zip, lint,
terraform fmt/validate e plans offline passaram. Nenhum plan cloud, login AWS,
deploy ou publicacao foi feito nesta etapa.

Primeiro objetivo: revisar e finalizar localmente T030/T034/T035/T031 e as
dependencias de rede/secrets do T021/T022. O Lambda authorizer existente so
aceita ADMIN e precisa ser evoluido para CUSTOMER por rota antes de homologacao.
Preserve links legados de tracking/aprovacao por token opaco. Nao marque tasks
de deploy/homologacao como concluidas sem evidencia real em AWS. Antes do
primeiro login AWS, confirme projeto, plano, spend limit e selected Region
no AWS Settings e apresente estimativa/risco/rollback para checkpoint. Leia
o mapa G0–G6 na seção 5 para ordem, dependencias e evidencias. Primeiro
checkpoint externo: login/leitura somente, sem mutações, com autorização
objetiva adicional; estimativa numérica da selected Region vem após a
confirmação do projeto e das dimensões de uso.
```
