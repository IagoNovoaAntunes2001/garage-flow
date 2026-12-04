# Handoff de implementação — fase 3 corporativa do Garage Flow

**Data:** 2026-12-04
**Workspace autorizado:** `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow`
**Escopo:** implementar o que falta da spec `004-fase-3-corporativa`, incluindo reprovisionamento AWS pago quando autorizado.

> **Interpretação da orientação “ainda que com custos”**: o responsável aceita custo AWS/Datadog para concluir a fase. Isso **não** elimina os pontos de confirmação antes de `terraform apply`, destruição, remoção de recursos, alteração de proteções, convite de colaboradores ou publicação de vídeo. A cada checkpoint, apresentar custo/risco/plano e aguardar confirmação objetiva.

## 0. Atualização de execução da Onda 0 — 2026-12-04

- PR #35 (`feature/fase3-observabilidade-datadog` → `develop`) foi aberto, passou nos checks `build`/`branch-policy` e foi integrado em 2026-12-04; jobs AWS/deploy ficaram skipped porque a base era `develop`.
- A branch local de trabalho `feature/fase3-corporativa` foi criada a partir da `develop` atualizada.
- A verificação de backup foi concluída sem baixar state: não há backup local aproveitável e o bucket antigo não pôde ser lido pela identidade AWS atualmente disponível. Detalhes em `docs/operations/terraform-state-backup-inventory.md`.
- A estratégia foi formalmente alterada para reprovisionamento greenfield em RFC-003 e ADR-005; T004 foi encerrada como decisão documentada, não como backup executado.
- T054–T058 permanecem abertas porque a validação de observabilidade foi em kind local e precisa ser repetida em EKS/AWS real.

## 1. Estado verificado no handoff original

> Esta seção descreve o ponto de partida anterior à execução da Onda 0. O item sobre ausência de PR foi superado pela integração da PR #35 registrada acima.

### Spec 003 — observabilidade/Datadog

- Está concluída no recorte validado: `T001`–`T051` marcadas.
- Commit final publicado: `6d593c9 docs: concluir validacao final da observabilidade` na branch `feature/fase3-observabilidade-datadog`.
- **Não há PR aberto** dessa branch no momento da verificação. Primeiro passo de higiene: abrir PR para `develop`, revisar e integrar conforme GitFlow.
- A validação foi em kind local, não EKS. Para a fase corporativa, observabilidade precisa ser revalidada no EKS real.

### Repositórios GitHub

Os quatro repositórios existem e são públicos:

- `garage-flow`
- `garage-flow-auth-lambda`
- `garage-flow-infra-kubernetes`
- `garage-flow-infra-database`

Nos três repositórios novos, `main` e `develop` existem, mas estavam **sem proteção** na leitura de 2026-12-04. No repositório `garage-flow`, `main` e `develop` estão protegidas com checks `build` e `branch-policy`, enforce admins e sem force push.

A presença de `soat-architecture` não pôde ser confirmada pela leitura disponível; tratar como pendente até evidência explícita.

### AWS/Terraform

- A infraestrutura AWS original foi removida por custo. Portanto, o plano antigo de “migrar state de recursos existentes” **não pode ser assumido**.
- Antes de qualquer implementação cloud, verificar se existe backup externo do Terraform state da fase 2. Se existir, usar como referência/auditoria; se não existir, registrar a decisão de reprovisionamento greenfield.
- Não executar `aws login`, criar projeto, provisionar recursos nem alterar billing sem confirmação no momento da execução.
- Confirmar no AWS Settings: projeto, plano FREE/PAID, spend limit, região selecionada e quem é owner. Recursos regionais devem ficar na região atribuída ao projeto.

## 2. Pendências reais da spec 004

A spec 004 tinha 72 tarefas abertas e 9 concluídas na leitura inicial. Há uma inconsistência planejada: T055–T058 de observabilidade podem estar parcialmente satisfeitas pela spec 003, mas continuam abertas porque a validação corporativa final em EKS ainda não existe. Reconciliar essas marcações no início da implementação, sem apagar a lacuna AWS/EKS.

Principais blocos abertos:

1. backup/inventário de state ou decisão formal de greenfield;
2. proteção de branches, colaborador `soat-architecture`, skeletons CI/CD e convenção de tags;
3. autenticação CPF por function serverless e autorização por dono;
4. separação real de Terraform/repos, CI/CD por ambiente e deploy automatizado;
5. infraestrutura reproduzível com API Gateway, Lambda, RDS e Kubernetes;
6. observabilidade corporativa no ambiente real;
7. notificações serverless;
8. diagramas, RFCs, ADRs, modelo relacional, READMEs, vídeo e PDF;
9. validação final de custos e desligamento/retenção conscientes.

## 3. Estratégia recomendada

### Princípio central

Como a infra antiga foi removida, priorizar **reprovisionamento limpo e reproduzível**, não migração cega de state. Tentar recuperar/inventariar state apenas para auditoria e para evitar conflitos de nomes/recursos. Não preservar duplicação entre repositórios nem entre states.

### Ordem de execução em ondas

#### Onda 0 — Higiene Git e reconciliação documental, sem custo

1. Abrir PR de `feature/fase3-observabilidade-datadog` para `develop` e integrar após checks/revisão.
2. Criar nova branch de trabalho a partir de `develop`, por exemplo `feature/fase3-corporativa`.
3. Reconciliar `specs/004-fase-3-corporativa/tasks.md`:
   - marcar o que já estiver objetivamente completo;
   - manter abertas as partes que dependem de EKS/AWS real;
   - registrar que a ausência da infra antiga altera a estratégia de migração.
4. Verificar existência de backup do Terraform state fora do repositório. Não copiar state nem segredos para o repo.
5. Atualizar RFC/ADR de migração para refletir greenfield/reprovisionamento quando aplicável.

**Saída:** base Git limpa, spec 004 consistente e decisão documentada sobre state.

#### Onda 1 — Governança dos quatro repositórios, sem custo AWS

Tarefas principais: T004–T013, T040–T043.

1. Configurar proteção de `main` e `develop` nos três novos repositórios:
   - PR obrigatório;
   - checks exigidos;
   - sem push direto;
   - sem force push/deletion;
   - enforce admins.
2. Confirmar/adicionar `soat-architecture` nos quatro repositórios e registrar evidência sem expor dados sensíveis.
3. Criar skeletons de CI/CD nos três novos repos:
   - auth-lambda: lint/test/build/plan;
   - infra-kubernetes: fmt/validate/plan;
   - infra-database: fmt/validate/plan.
4. Definir convenção de tags: `project=garage-flow`, `env=homologacao|producao`, `owner`, `cost-center` quando suportado.
5. Configurar environments GitHub `homologacao` e `producao`, secrets/variables somente por nome no documento.
6. Validar que push direto é bloqueado e PRs acionam checks.

**Checkpoint externo:** alterar proteções/colaboradores exige confirmação imediata, mesmo sendo sem custo.

#### Onda 2 — Contratos, skeletons e implementação local, sem custo AWS

Tarefas principais: T014–T021, T024–T026, T059–T068, T075/T077/T078 iniciais.

1. Fechar contrato OpenAPI do login CPF.
2. Implementar validação de CPF, lookup de cliente e emissão JWT com testes locais/fakes.
3. Implementar autorização por dono na aplicação e testes de acesso cruzado.
4. Definir compatibilidade dos tokens de tracking/aprovação atuais.
5. Criar skeleton real do repositório `garage-flow-auth-lambda` com empacotamento e testes.
6. Desenhar notificações serverless e implementar/testar a function localmente.
7. Criar diagramas, RFCs, ADRs, modelo relacional e documentação que não dependem de deploy.

**Saída:** código e contratos prontos para deploy, com testes locais passando.

#### Onda 3 — Fundação AWS paga: banco e plataforma

Tarefas principais: T029–T039, T045–T052.

Antes de começar:

1. Confirmar explicitamente: projeto AWS, plano FREE/PAID, spend limit, região, estimativa de custo, janela de uso e critério de desligamento.
2. Confirmar se haverá um único cluster/RDS físico compartilhado por homolog/prod — decisão já aceita em princípio, mas revalidar porque aumenta risco operacional.
3. Criar backends/state separados por repositório/ambiente, com versionamento e bloqueio adequados. Não copiar segredos para state legível.
4. Provisionar primeiro `garage-flow-infra-database` em homologação:
   - VPC/dependências mínimas conforme contrato;
   - RDS privado;
   - secrets e security groups mínimos;
   - backup/retenção definidos.
5. Provisionar `garage-flow-infra-kubernetes`:
   - VPC/EKS/ECR;
   - API Gateway/NLB/VPC Link;
   - roles/pipelines;
   - Karpenter somente se necessário e autorizado.
6. Validar `terraform plan` de cada repo sem destroy/recreate inesperado antes de qualquer apply posterior.
7. Configurar pipelines `develop`→homologação e `main`→produção com aprovação quando fizer sentido.

**Checkpoints obrigatórios:** antes de cada `terraform apply`; antes de ampliar nós/instâncias; antes de criar produção; antes de qualquer destroy.

#### Onda 4 — Deploy da aplicação e autenticação CPF em homologação

Tarefas principais: T021–T028, T039, T052.

1. Publicar imagem da aplicação no ECR e implantar no namespace de homologação.
2. Implantar Lambda de autenticação e integrar endpoint público no API Gateway.
3. Evoluir Lambda authorizer para aceitar CUSTOMER conforme rota.
4. Validar cenários:
   - CPF válido/ativo recebe JWT;
   - CPF inválido/inexistente/inativo não recebe;
   - token expirado/inválido falha;
   - cliente não acessa dados de outro cliente;
   - regressão ADMIN.
5. Validar abertura de OS end-to-end.
6. Confirmar logs/metrics sem CPF completo.

#### Onda 5 — Notificações serverless em homologação

Tarefas principais: T075–T081.

1. Provisionar fila/barramento, DLQ, permissões mínimas e serviço de email gerenciado.
2. Adaptar aplicação para publicar eventos mantendo outbox/confiabilidade na transição.
3. Implantar function consumidora e templates.
4. Validar mudança de status → evento → function → email em caixa de teste.
5. Validar falha/DLQ/reprocessamento.
6. Documentar rollback e custos.

#### Onda 6 — Observabilidade corporativa no EKS real

Tarefas principais: T054–T058 da spec 004 e lacunas finais da spec 003.

1. Instalar Datadog Agent/Cluster Agent no EKS usando os artefatos já validados, com revisão de `tlsVerify` e demais diferenças kind/EKS.
2. Recriar/adaptar métricas, logs, traces, dashboards e monitores para `env=homologacao` real.
3. Validar HPA/CPU/memória/restarts com pelo menos um cenário controlado seguro.
4. Revalidar ausência de dados sensíveis e custos/cardinalidade.
5. Medir performance com Agent/tracer no cluster real e registrar evidência.
6. Atualizar runbooks e procedimento de desativação.

#### Onda 7 — Produção, evidências e entrega

Tarefas principais: T044, T059–T074.

1. Repetir deploy em produção somente depois de homologação estável.
2. Validar deploy automático com mudança pequena/reversível em cada repositório.
3. Revisar checklist do enunciado nos quatro repositórios.
4. Confirmar `soat-architecture` novamente e registrar evidência final.
5. Gravar vídeo de até 15 minutos cobrindo:
   - autenticação CPF;
   - pipelines;
   - deploy;
   - APIs protegidas;
   - dashboard;
   - logs;
   - traces;
   - alertas/notificações quando implementados.
6. Criar PDF final com links dos quatro repos, vídeo, documentação e confirmação de acesso.
7. Fazer retrospectiva de custos AWS+Datadog e decidir explicitamente o que permanece ativo.

## 4. Custos e controles mínimos

Não usar estimativa inventada. Antes do primeiro apply, montar estimativa com preços atuais da região selecionada. Os principais geradores de custo esperados são:

- EKS control plane;
- nodes EC2;
- NAT Gateway/tráfego;
- RDS PostgreSQL e storage/backup;
- API Gateway/NLB/ECR;
- Lambda/SQS/SNS/EventBridge/SES — normalmente menores, mas não zero;
- Datadog hosts, métricas customizadas, logs/traces/indexing;
- repositórios/runners/CI quando houver minutos ou infra dedicada.

Controles obrigatórios:

1. confirmar spend limit no AWS Settings;
2. criar/verificar budget/alerta de custo no Billing Console quando permitido;
3. usar a menor capacidade que ainda demonstre os requisitos;
4. evitar produção permanentemente ligada se o objetivo acadêmico não exigir;
5. registrar diariamente custo acumulado durante a implementação paga;
6. preservar evidências antes de desligar;
7. desligar por ordem segura, com aprovação, e documentar reaprovisionamento.

## 5. Guardrails permanentes

- Não usar nem apagar `/Users/yasminramosnovoa/IdeaProjects/tech-challenge`.
- Não usar, parar ou apagar containers legados `tech-challenge-*` sem autorização.
- Não remover cluster kind `garage-flow-obs` nem sink `mailpit-t039` sem confirmação.
- Não fazer force push, reset destrutivo, `git clean` ou remoção de trabalho alheio.
- Não alterar recursos DossiVerde/Datadog fora do escopo `Garage Flow —`/`project:garage-flow`.
- Não imprimir nem persistir secrets, tokens, CPF completo, destinatário de alerta ou state com dados sensíveis.
- Não criar/alterar AWS sem confirmação do projeto/região/plano/spend limit e aprovação do plano imediato.
- Não executar `terraform destroy` ou deletar recursos sem snapshot/plan revisado e autorização explícita.
- Não representar validação kind como validação EKS/AWS.

## 6. Critérios de pronto da implementação corporativa

- Quatro repositórios públicos com `main`/`develop` protegidas, checks e `soat-architecture` confirmado.
- Pipelines CI/CD independentes, com `develop` implantando homologação e `main` produção.
- Terraform separado por repositório, sem state duplicado e sem destroy/recreate inesperado.
- RDS/EKS/API Gateway/Lambda reproduzíveis e demonstráveis.
- Login por CPF funcionando com JWT e autorização por dono.
- Notificações serverless funcionando com DLQ/rollback documentado.
- Observabilidade validada no EKS real, incluindo dashboards, logs, traces, alertas e custo/cardinalidade.
- Documentação, diagramas, RFCs, ADRs, modelo ER, READMEs, OpenAPI/Postman, vídeo e PDF completos.
- Evidência final de custos e decisão explícita de desligamento/retenção.

## 7. Prompt sugerido para a próxima sessão

```text
Estamos continuando o Garage Flow para implementar a fase 3 corporativa completa.

Trabalhe apenas em `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow`.
Leia primeiro `docs/development/phase-3-corporate-implementation-handoff.md`,
depois `specs/004-fase-3-corporativa/tasks.md`, `plan.md`, `repo-inventory.md`
e `gap-analysis.md`.

Aceito custos AWS/Datadog para concluir a fase, mas antes de cada ação externa
com custo ou efeito real — login AWS, terraform apply/destroy, criação/alteração
de recursos, proteções de repositório, convites, deploys ou publicação — apresente
o plano/custo/risco e aguarde confirmação explícita.

Primeiro objetivo: executar a Onda 0 do handoff — integrar a branch finalizada
de observabilidade, reconciliar o estado da spec 004, verificar se existe backup
externo do Terraform state e decidir/documentar greenfield versus migração.
Não faça force push, não apague trabalho alheio e não use o clone antigo.
```
