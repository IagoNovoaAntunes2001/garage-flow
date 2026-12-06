# Handoff operacional — fase 3 após merge até `main`

**Data:** 2026-12-06

**Escopo:** estado operacional do Garage Flow depois da homologação temporária, da reconciliação documental, do versionamento em quatro repositórios e da promoção de `develop` até `main`.

> **Estado deste arquivo:** consolidado como handoff operacional ativo após os merges. Alterações devem ocorrer por PR pequeno de documentação; não fazer push direto em `develop` ou `main`.

## 1. Fonte primária de verdade

Para entender conformidade, lacunas e evidências da fase 3, começar por:

- `docs/operations/phase-3-requirements-de-para.md`

Este handoff resume o estado Git/GitHub e operacional no momento em que foi gerado. Handoffs operacionais anteriores foram consolidados neste documento e removidos da documentação ativa; consultar o histórico Git somente quando for necessário recuperar contexto histórico.

## 2. Repositórios autorizados

Usar somente:

- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow`
- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-auth-lambda`
- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-infra-kubernetes`
- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-infra-database`

Não usar `IdeaProjects/tech-challenge`. Não tocar recursos/states do DossiVerde.

## 3. Guardrails obrigatórios

- Não executar `terraform apply`, deploy AWS, alteração IAM, alteração de cluster ou teardown/destroy sem checkpoint explícito.
- Não mergear novos PRs sem autorização explícita.
- Não usar bypass, admin override ou enfraquecer proteções de branch.
- Não apagar branches remotos sem autorização destrutiva específica.
- Não reescrever histórico Git sem decisão separada.
- Não commitar cópias renderizadas de manifests nem reintroduzir imagem/registry/endpoints reais nos manifests públicos.
- Produção não foi deployada e não deve ser habilitada nesta trilha sem nova decisão.
- Nenhum teardown/destroy está autorizado.

## 4. Estado Git/GitHub atual

### 4.1 PRs de feature mergeados em `develop`

| Repositório | PR de feature | Branch | Estado |
|---|---:|---|---|
| `garage-flow` | #41 | `feature/fase3-workload-e2e` | `MERGED` |
| `garage-flow-auth-lambda` | #5 | `feature/fase3-cpf-auth-homologacao` | `MERGED` |
| `garage-flow-infra-kubernetes` | #4 | `feature/fase3-platform-homologacao` | `MERGED` |
| `garage-flow-infra-database` | #4 | `feature/fase3-rds-homologacao` | `MERGED` |

### 4.2 PRs de promoção mergeados em `main`

| Repositório | PR `develop -> main` | Estado | Observação |
|---|---:|---|---|
| `garage-flow` | #42 | `MERGED` | exigiu sincronização prévia pelo PR #43 |
| `garage-flow-auth-lambda` | #6 | `MERGED` | checks verdes |
| `garage-flow-infra-kubernetes` | #5 | `MERGED` | checks verdes |
| `garage-flow-infra-database` | #5 | `MERGED` | checks verdes |

PR auxiliar:

- `garage-flow` PR #43, branch `chore/sync-main-into-develop`, foi mergeado em `develop` somente para incorporar o merge histórico da `main`. Não houve diferença de arquivos nesse PR.

### 4.3 Relação final entre branches

Na última verificação local após fetch:

- `origin/main` e `origin/develop` têm diff de conteúdo vazio nos quatro repositórios;
- `main` está um merge commit à frente de `develop` em cada repositório, o que é esperado após merge commit de promoção;
- não há diferença funcional entre `main` e `develop` nesse momento.

Commits finais de merge em `main`:

| Repositório | Merge commit final em `main` |
|---|---|
| `garage-flow` | `75140b738ef6993da7d884fa80db116d5cba83ba` |
| `garage-flow-auth-lambda` | `c2e4aac8ea0a48f4a2a2bd4ec24526d8d3aa62ae` |
| `garage-flow-infra-kubernetes` | `9e5300433375ee9db1bad8787833f31fa3e4f6e7` |
| `garage-flow-infra-database` | `fbb316c502a96bbb4c458636553360af48af04f7` |

## 5. Resultado dos workflows após promoção

### Repositórios auxiliares

Os pushes finais em `main` terminaram com workflow `success` em:

- `garage-flow-auth-lambda`;
- `garage-flow-infra-kubernetes`;
- `garage-flow-infra-database`.

### Aplicação `garage-flow`

O workflow disparado pelo merge final em `main` terminou assim:

- `build`: `success`;
- `karpenter`: `skipped`;
- `database`: `skipped`;
- `deploy`: `skipped`.

Os skips ocorreram porque os gates de automação AWS estavam desligados:

- `AWS_DEPLOY_ENABLED=false`;
- `KARPENTER_ENABLED=false`;
- `DATABASE_PROVISION_ENABLED=false`.

Portanto, o merge até `main` **não executou apply, deploy, push de imagem ou alteração AWS/Kubernetes**.

## 6. Validações executadas antes do versionamento/promoção

Resumo das evidências locais e de CI já executadas:

- Terraform:
  - `fmt` válido;
  - `init -backend=false` válido;
  - `validate` válido;
  - plans offline sem recursos passaram nos roots relevantes;
  - modo offline usa credenciais placeholder somente para satisfazer o provider AWS em CI; quando os feature flags estão ligados, a validação real de credenciais/account continua obrigatória.
- `garage-flow-auth-lambda`:
  - Ruff passou;
  - testes unitários passaram;
  - `scripts/package.py --verify --require-ca` gerou zip válido.
- `garage-flow`:
  - `./gradlew test --rerun-tasks` passou antes do versionamento;
  - CI `build` passou nos PRs e no push final de `main`.
- Manifests Kubernetes:
  - parse YAML passou;
  - manifests versionados usam placeholders não resolváveis para imagem/tag/host RDS.
- Varredura do diff dos PRs de feature:
  - zero private keys;
  - zero JWTs;
  - zero AWS access key IDs;
  - zero endpoints RDS reais;
  - zero hosts reais `execute-api`;
  - zero account IDs em ARN/ECR nas alterações recém-publicadas.

## 7. Classificação dos achados do diff acumulado `main..develop`

Antes da promoção, o diff acumulado foi reexaminado porque `develop` continha trabalho anterior aos quatro PRs. Achados classificados:

- fixtures de teste com senhas/secrets sintéticos, já documentados em auditoria;
- placeholders de documentação/teste, incluindo host `example.execute-api...`;
- nomes de variáveis/funções contendo `secret`, `token` ou `password`, sem credencial real;
- templates IAM com ARNs parametrizados para Secrets Manager, sem valor de segredo;
- um account ID aparece em documentação operacional antiga já presente em `develop`; não é credencial, mas deve ser tratado como item de higiene/sanitização futura se a política for não expor account IDs.

Não foi encontrada credencial real nos arquivos rastreados analisados.

### Artefatos locais que não devem ser commitados

Foram observados arquivos locais ignorados de state/backup Terraform sob o repositório `garage-flow-infra-kubernetes`, como `terraform.tfstate.backup` e/ou `terraform.tfstate.pre-migration-*` em diretórios de bootstrap. Eles **não estavam rastreados no diff promovido**, mas podem conter metadados de project/account e não devem ser commitados nem tratados como backend remoto autoritativo.

## 8. Estado de homologação já comprovado

Fatos já validados na homologação real:

- RDS PostgreSQL privado provisionado;
- bancos lógicos de homologação/produção, roles/grants e TLS validados;
- Lambda de login por CPF e Lambda authorizer deployados;
- API Gateway com login público e rotas customer/admin protegidas;
- EKS com Pod Identity, Secrets Store CSI Driver/Provider, `vpc-cni` com NetworkPolicy e deployment endurecido;
- deployment `homologacao/garage-flow` estabilizado em 2/2 réplicas;
- imagem final x86_64 publicada por digest imutável;
- scan ECR final com zero findings;
- fluxo E2E principal validado com massa sintética:
  - login admin/customer;
  - JWT customer sem CPF;
  - isolamento por dono;
  - criação/consulta de OS;
  - tracking com token;
  - aprovação;
  - início de execução;
- logs sanitizados sem CPF completo, JWT, senha ou secret;
- produção não foi deployada.

## 9. Branches remanescentes e limpeza opcional

Os merges não apagaram branches porque `delete_branch_on_merge` está desligado nos repositórios.

Branches que podem existir remotamente e merecem revisão antes de limpeza:

- branches `feature/fase3-*` já mergeados;
- `chore/sync-main-into-develop` em `garage-flow`;
- branches antigas `homologacao/fase3-*` usadas nos PRs substituídos e fechados.

Não apagar nenhum deles sem aprovação destrutiva explícita. Antes de apagar, confirmar que:

1. o conteúdo está contido em `main`/`develop`; ou
2. o branch é intencionalmente obsoleto e não contém trabalho único.

## 10. Pendências técnicas que continuam abertas

Ordem recomendada:

1. **Tracking sem `X-Service-Order-Token`**
   - hoje retorna 500 em vez de 4xx;
   - causa provável: `MissingRequestHeaderException` não mapeado em `GlobalExceptionHandler`;
   - criar teste de regressão antes do fix;
   - fazer em branch/PR separado.

2. **HPA/capacidade**
   - HPA escalou 2→4, mas pods extras ficaram pending porque dois nodes não tinham memória;
   - não há node autoscaler validado;
   - decidir entre Karpenter, cluster-autoscaler, capacidade fixa ou ajuste de HPA/requests;
   - não alterar cluster/manifests antes de planejar.

3. **Notificações serverless**
   - fila/event bus;
   - DLQ;
   - consumer function;
   - managed email service;
   - publicação pela aplicação/outbox;
   - testes e E2E.

4. **CD real nos quatro repositórios**
   - plan em PR;
   - deploy de homologação a partir de `develop`;
   - deploy de produção a partir de `main`;
   - environments/approvals/secrets GitHub;
   - revisar gates atualmente desligados antes de qualquer ativação.

5. **Reorganização final dos repositórios**
   - incluir tratamento do legado `infra/` ainda presente no repositório da aplicação.

6. **Observabilidade**
   - instalar/validar Datadog ou equivalente aprovado no EKS real;
   - artefatos atuais de Datadog ainda não comprovam coleta do workload real.

7. **Custos e tags**
   - ativar/consolidar cost allocation tags antes de afirmar custo exato do Garage Flow;
   - leitura atual pode misturar custos de outros trabalhos no mesmo project AWS.

8. **Divergência temporária de backup RDS**
   - homologação real está com retenção de 1 dia porque o plano FREE rejeitou 7 dias;
   - default versionado permanece 7 dias;
   - divergência documentada como temporária em `database-bootstrap.md`.

9. **Higiene documental**
   - decidir se account IDs em documentação antiga devem ser removidos ou mascarados.

10. **Entrega final**
    - diagramas finais;
    - polish de READMEs;
    - vídeo;
    - PDF;
    - submissão no portal;
    - confirmação de acesso de `soat-architecture`.

## 11. Primeira ação recomendada da próxima sessão

1. Ler `docs/operations/phase-3-requirements-de-para.md` e este handoff.
2. Confirmar estado Git atual:

   ```sh
   git fetch origin main develop
   git diff --stat origin/main origin/develop
   git status --short --branch
   ```

3. Confirmar workflows/PRs com `gh`, sem presumir que o estado anterior continua igual.
4. Decidir explicitamente o próximo recorte:
   - começar o fix do tracking sem token; ou
   - planejar HPA/capacidade.
5. Não ativar gates de deploy, executar apply, alterar cluster ou apagar branches sem novo checkpoint.
