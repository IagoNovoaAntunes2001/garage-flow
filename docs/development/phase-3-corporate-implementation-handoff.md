# Handoff de implementação — fase 3 corporativa do Garage Flow

**Data da atualização:** 2026-12-04, após integração da autorização por dono
**Workspace autorizado principal:** `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow`
**Workspaces irmãos autorizados:**

- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-auth-lambda`
- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-infra-kubernetes`
- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-infra-database`

**Escopo:** continuar a spec `004-fase-3-corporativa`, incluindo reprovisionamento AWS somente após checkpoint explícito.

> **Regra permanente de checkpoint:** a aceitação de custos AWS/Datadog não elimina confirmação antes de login AWS, criação de projeto, alteração de billing/spend limit, `terraform apply/destroy`, deploy, alteração de proteções/colaboradores, push/PR/merge ou publicação de vídeo. Antes de cada ação externa, apresentar plano/custo/risco e aguardar confirmação objetiva.

## 1. Estado estável verificado agora

Antes deste handoff, os quatro repositórios estavam em `develop`, sincronizados com `origin/develop` e sem alterações locais de implementação pendentes. Este arquivo foi atualizado depois dessa verificação em branch documental local.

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

Última contagem validada: **81 tasks totais, 25 concluídas, 56 abertas**.

Concluídas recentemente:

- T013 — convenção única de tags/nomes;
- T014–T020 — contrato, validação CPF, lookup, acesso mínimo, JWT e testes da function;
- T023 — validação CUSTOMER na camada da aplicação;
- T024 — autorização por dono;
- T026 — testes de acesso autenticado, acesso cruzado, token expirado/inválido e regressão ADMIN;
- T029 — inventário documental greenfield inicial dos repositórios de infraestrutura.

Não marcar como concluídas apenas porque há código local ou testes locais:

- T021/T022 — Terraform real da Lambda e rota/integração no API Gateway ainda não existem;
- T025 — compatibilidade/migração dos tokens opacos de tracking/aprovação ainda não foi documentada;
- T027 — validação em homologação não ocorreu;
- T028 — threat model final ainda precisa de atualização com as decisões implementadas;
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

### Passo imediato sem custo AWS

1. **T025** — criar `docs/security/customer-token-migration.md`:
   - documentar convivência dos tokens opacos de tracking/aprovação com JWT CUSTOMER;
   - não quebrar links já emitidos;
   - definir se JWT vira primeira barreira e token opaco continua como prova de posse do link;
   - documentar revogação/expiração/limitações e critério de migração.
2. **T028 parcial** — atualizar threat model com o que já foi implementado, sem declarar validação cloud.
3. Revisar contratos em `docs/architecture/phase-3-repo-contracts.md` antes do Terraform real.

### Depois, ainda sem apply

4. **T021** — implementar Terraform real de `garage-flow-auth-lambda:infra/`:
   - Lambda, log group com retenção, role mínima, secret references, VPC somente se necessária;
   - empacotamento reproduzível;
   - outputs necessários para API Gateway;
   - docs de rollback.
5. **T022** — implementar contrato/Terraform da rota pública de autenticação no API Gateway em `garage-flow-infra-kubernetes`, mantendo separação de ownership e consumindo outputs/state remoto read-only.
6. Atualizar testes/plans locais e só então pedir checkpoint de publicação.

### Antes de cloud paga

7. Configurar environments GitHub `homologacao`/`producao` somente após listar nomes de secrets/variables, sem gravar valores no documento.
8. Preparar estimativa AWS/Datadog e plano de desligamento/retenção.
9. Somente após aprovação explícita: login AWS, backend remoto, apply em homologação.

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
`gap-analysis.md`, `docs/architecture/phase-3-repo-contracts.md` e
`docs/security/cpf-auth-threat-model.md`.

Não use o clone antigo `/Users/yasminramosnovoa/IdeaProjects/tech-challenge`.
Não faça force push, não apague trabalho alheio, não toque recursos DossiVerde
e não represente validação kind como validação EKS/AWS.

Aceito custos AWS/Datadog para concluir a fase, mas antes de cada ação externa
com custo ou efeito real — login AWS, terraform apply/destroy, criação/alteração
de recursos, proteções de repositório, convites, pushes/PRs/merges, deploys ou
publicação — apresente plano/custo/risco e aguarde confirmação explícita.

Primeiro objetivo: continuar pelas tarefas locais sem custo, começando por T025
(compatibilidade/migração dos tokens de tracking/aprovação) e atualização parcial
do threat model; depois preparar T021/T022 sem executar apply. Não marque tasks
de deploy/homologação como concluídas sem evidência real em AWS.
```
