# Handoff operacional — concluir homologação temporária (pontos 1–5)

**Data:** 2026-12-05  
**Escopo:** continuar a fase 3 corporativa do Garage Flow do ponto 1 (RDS/segredos) ao ponto 5 (validação end-to-end).  
**Não é autorização genérica:** cada apply, deploy, alteração IAM, publicação ou destroy exige checkpoint explícito próprio.

## Reconciliação operacional — 2026-12-06

**Status deste handoff:** os pontos 1–5 abaixo foram executados em homologação real. As seções históricas seguintes permanecem como contexto de como a trilha foi conduzida, mas contêm afirmações hoje desatualizadas — por exemplo, já existem rotas API Gateway, authorizer, workload Kubernetes e aplicação pública temporária. Para a avaliação atual de conformidade e o plano da próxima sessão, usar como fonte primária:

- `docs/operations/phase-3-requirements-de-para.md`

### Estado resumido após a execução

- RDS PostgreSQL privado provisionado; bancos lógicos de homologação/produção, roles/grants e TLS validados.
- Lambda de login por CPF e Lambda authorizer deployados.
- API Gateway com rota pública de login, rotas customer/admin protegidas e backend alcançável.
- EKS com Pod Identity, Secrets Store CSI Driver/Provider, `vpc-cni` com NetworkPolicy e deployment endurecido.
- Deployment `homologacao/garage-flow` estável em 2/2 réplicas após oscilação inicial do HPA.
- Imagem final x86_64 publicada por digest imutável; scan ECR final com 0 findings.
- Fluxo E2E principal validado com massa sintética: login admin/customer, JWT customer sem CPF, isolamento por dono, criação/consulta de OS, tracking com token, aprovação e início de execução.
- Varredura sanitizada recente não encontrou CPF completo, JWT, senha ou secret em logs da aplicação.

### Manifests Kubernetes versionados

Os manifests em `garage-flow/k8s/` foram preparados para versionamento público com placeholders não resolváveis para imagem/tag e host privado do RDS. Para uso operacional local, renderizar uma cópia efêmera — por exemplo sob `/tmp` — sem editar os arquivos versionados:

```sh
GARAGE_FLOW_IMAGE='<referencia-imutavel-da-imagem>' \
GARAGE_FLOW_IMAGE_TAG='<tag-ou-versao-da-imagem>' \
GARAGE_FLOW_DATABASE_HOST='<host-privado-do-rds>' \
scripts/render-k8s-manifests.sh /tmp/garage-flow-k8s-rendered
```

O script somente copia/substitui os manifests e não acessa AWS nem Kubernetes. Revisar a cópia renderizada antes de qualquer `kubectl apply`; apply/deploy continua exigindo checkpoint próprio. Não commitar a cópia renderizada nem reintroduzir registry/endpoint reais nos manifests versionados.

### Pendências que passam a orientar a próxima sessão

1. Versionar/reconciliar as mudanças locais em PRs pequenos; nada foi commitado/pushed nesta trilha.
2. Corrigir o erro de contrato em tracking sem `X-Service-Order-Token`, que retorna 500 em vez de 4xx.
3. Decidir HPA/capacidade e produzir validação controlada de escalabilidade.
4. Implementar notificações serverless, ainda ausentes.
5. Implementar CD automático de homologação/produção nos quatro repositórios.
6. Instalar/validar observabilidade Datadog ou equivalente no EKS real.
7. Completar documentação final, vídeo, PDF e confirmação de acesso de `soat-architecture`.
8. Ativar/consolidar cost allocation tags antes de afirmar custo exato do Garage Flow; a leitura de billing atual mistura recursos de outros trabalhos no mesmo project AWS.

Nenhum teardown/destroy está autorizado. Produção não foi deployada.

## Repositórios autorizados

Usar somente:

- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow`
- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-auth-lambda`
- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-infra-kubernetes`
- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-infra-database`

Não usar `IdeaProjects/tech-challenge`. Não tocar recursos/states do DossiVerde. Existem diffs locais não publicados; não resetar nem descartar. Não fazer push/PR sem checkpoint GitHub.

## Estado AWS atual confirmado

- Project alvo: o project AWS atualmente conectado para Garage Flow.
- Region: `us-east-2`.
- Plano observado anteriormente: FREE/ACTIVE; créditos são compartilhados com outros projetos, incluindo DossiVerde. Custos já estão correndo.
- Backend Terraform: bucket `garage-flow-tfstate-65bffaaaac8a-us-east-2`, SSE-S3, versionado, bloqueio público, lockfile nativo (`use_lockfile=true`).
- Roles existentes:
  - `garage-flow-state-backend-deployer` — bootstrap/state backend apenas;
  - `garage-flow-platform-deployer` — usada pela plataforma e já com permissões first-apply ampliadas;
  - `garage-flow-database-deployer` — ainda sem permissões de provisionamento RDS;
  - `garage-flow-auth-homologacao-deployer` — ainda sem permissões de provisionamento Lambda.
- Não criar role de produção nem deploy de produção nesta trilha.

## Plataforma já provisionada

A fundação da plataforma está criada e verificada:

- EKS `garage-flow-shared`: `ACTIVE`, Kubernetes `1.37` em `STANDARD_SUPPORT` no momento da verificação;
- node group `application-*`: `ACTIVE`;
- addons: `vpc-cni`, `coredns`, `kube-proxy`, `metrics-server`, `eks-pod-identity-agent`;
- endpoint público EKS restrito a exatamente um `/32` do IP operacional da época; endpoint privado também habilitado;
- VPC, subnets públicas/privadas, NAT/EIP, rotas, SGs, ECR, KMS, endpoint interface privado do Secrets Manager, NLB interno e API Gateway HTTP API com stage `$default`;
- **não há rotas API Gateway, authorizer, Lambda permission, workload Kubernetes ou aplicação pública ainda**.

State da plataforma:

```text
garage-flow-infra-kubernetes/shared/terraform.tfstate
```

O resultado efetivo da fundação foi 75 recursos gerenciados, após uma sequência parcial 64 + creates subsequentes. O apply final restante terminou com `7 added, 0 changed, 0 destroyed`.

## Lições IAM obrigatórias — não repetir os mesmos erros

O Autopilot 0.4.0 não cobriu tudo. A plataforma só foi concluída depois de adicionar manualmente, com revisão:

- `ec2:DescribeAvailabilityZones`, `eks:DescribeAddonVersions`, `ssm:GetParameter` para data sources;
- `iam:GetRole` para `aws_iam_session_context` e validação da SLR de nodegroup;
- `ec2:GetSecurityGroupsForVpc` para `CreateLoadBalancer` do NLB;
- `apigateway:TagResource` para VPC Link/stage — Access Analyzer pode reportar INVALID_ACTION, mas o runtime API Gateway v2 exigiu a ação literal; há discrepância documental AWS;
- `ec2:RunInstances` para node group com launch template;
- permissões CloudWatch Logs delivery/resource-policy para access logging do API Gateway:
  - `logs:CreateLogDelivery`, `Get/List/Update/DeleteLogDelivery`;
  - `logs:PutResourcePolicy`, `logs:DescribeResourcePolicies`;
  - leitura de log groups/streams/events conforme documentação de HTTP API access logs;
- o limite de **10.240 bytes agregados por inline policies da role** foi atingido. Não ampliar inline policies sem calcular o tamanho compacto total da role.

Ampliações atuais que devem ser revisadas/endurecidas depois da demo:

- `iam:GetRole` está mais amplo em `role/*` porque a validação da SLR do EKS falhou com escopo nominal;
- `ec2:RunInstances` foi compactado para `arn:aws:ec2:<region>:<project>:*/*` mais AMI/snapshot públicos por causa do limite de tamanho;
- não tratar essas formas como baseline corporativa final.

Se `aws configure export-credentials` ou STS falhar com sessão expirada, rodar `aws login` somente após confirmação do usuário. Não imprimir credenciais, account ID, IP público nem segredos.

## Guardrails operacionais

1. Antes de qualquer plan/apply, confirmar project/Region e revalidar custos/versões.
2. Usar a role deployer específica do boundary como backend e provider. Não usar a role operadora como identidade de workload.
3. Gerar plano salvo em `/tmp` com `umask 077`; nunca imprimir plano completo.
4. Comparar ações exatas antes de aplicar. Abortar em update/delete/replacement inesperado.
5. Não fazer cleanup automático em falha parcial. Inventariar o que foi criado, documentar e pedir decisão.
6. Nunca colocar senhas/segredos em Terraform state ou tfvars. Terraform cria somente containers de secrets; valores são escritos fora do state.
7. Não habilitar produção nem `garage-flow-auth-producao-deployer`.
8. Não destruir nada nesta trilha. Teardown/snapshot/remoção será uma fase posterior com checkpoints destrutivos explícitos.
9. Monitorar custo diariamente; FREE não significa gratuito e os créditos são compartilhados.

## Ponto 1 — RDS, segredos, grants e TLS

Objetivo: banco privado PostgreSQL 16, secrets preenchidos fora do state, roles/grants mínimos e prova TLS.

Artefatos locais:

- root Terraform: `garage-flow-infra-database/terraform`;
- variáveis em `terraform/variables.tf`;
- `database.tf` já prepara SG privado, subnet group, parameter group com `rds.force_ssl=1`, RDS `db.t4g.micro` Single-AZ, gp3 20 GB, backup 7 dias, deletion protection, final snapshot obrigatório e `prevent_destroy`;
- secrets containers planejados: `garage-flow/homologacao/database-app`, `garage-flow/homologacao/database-readonly` e equivalentes de produção, mas produção não deve ser usada agora.

Ordem obrigatória:

1. Ler outputs do state da plataforma: `vpc_id`, `private_subnet_ids`, `node_security_group_id`.
2. Revalidar em `us-east-2` uma minor PostgreSQL 16 disponível para `db.t4g.micro`/gp3. Anteriormente foi observado PostgreSQL `16.16`; revalidar, não presumir.
3. Preparar policy de provisionamento para `garage-flow-database-deployer` com `iam-policy-autopilot` a partir de plan JSON real, depois revisar manualmente data sources e operações ocultas. Não copiar cegamente a policy da plataforma.
4. Checkpoint IAM separado para anexar permissões ao database deployer.
5. Ativar backend local do database deployer na key apropriada de `garage-flow-infra-database/shared/terraform.tfstate` ou key definida no contrato; confirmar antes.
6. Gerar plan real com `enable_database=true`, `final_snapshot_identifier` único e dados privados da plataforma.
7. Revisar exatamente creates/updates/deletes e custo. Checkpoint de apply separado.
8. Aplicar somente o plano exato. Espera-se RDS privado, sem acesso público.
9. Depois do RDS, bootstrap SQL fora do state:
   - obter credencial master gerenciada pelo RDS/Secrets Manager sem imprimir valor;
   - criar bancos/roles necessários;
   - criar usuário de aplicação e usuário read-only da autenticação;
   - conceder somente grants necessários;
   - provar que o usuário read-only não escreve e que a aplicação não tem privilégios excessivos;
   - gravar credenciais nos secrets containers já criados, sem imprimir valores.
10. Validar TLS usando o bundle RDS oficial empacotado no zip da Lambda e/ou cliente com CA verificada. Não desabilitar verificação TLS.
11. Documentar evidências sanitizadas e marcar tasks relacionadas somente quando a prova real existir.

Riscos especiais: `prevent_destroy` e deletion protection são intencionais; qualquer remoção futura exige desproteção explícita e checkpoint destrutivo. Snapshot final continua cobrando se retido.

## Ponto 2 — Lambda de autenticação

Objetivo: deploy da function e do authorizer em homologação, em VPC privada, com JWT e acesso read-only ao PostgreSQL.

Artefatos locais:

- root Terraform: `garage-flow-auth-lambda/infra`;
- código: `garage-flow-auth-lambda/src/garage_flow_auth`;
- testes locais já passaram anteriormente: 19 testes Python, Ruff e verificação de zip;
- bundle CA RDS oficial já incluído no zip com hash fixado localmente, mas ainda sem prova TLS real.

O Terraform da function espera, entre outros:

- zip local verificado (`package_path`);
- `vpc_id`, `private_subnet_ids` da plataforma;
- `database_security_group_id` e host do database state;
- SG do endpoint privado Secrets Manager da plataforma;
- ARNs de `customer_jwt_secret`, `admin_jwt_secret` e `readonly_credentials_secret`;
- `database_ca_bundle_path`, database name/port.

Ordem obrigatória:

1. Garantir que o Ponto 1 tenha secrets reais e ARNs corretos.
2. Definir/gerar segredos JWT fora do state. Não imprimir nem commitar. Confirmar se `admin_jwt_secret` já existe ou precisa ser criado por processo separado.
3. Rebuild do zip somente depois de rodar testes/Ruff; verificar presença do CA bundle e hash.
4. Gerar plano Terraform real da function com `enable_customer_auth=true` usando `garage-flow-auth-homologacao-deployer`.
5. Gerar/revisar policy do deployer com Autopilot a partir do plano real, com checkpoint IAM separado. Esperar necessidade de permissões Lambda, IAM execution roles, SG/rules, CloudWatch Logs e leituras associadas.
6. Aplicar function somente após checkpoint específico.
7. Invocar/testar de forma controlada:
   - CPF inválido não deve chamar banco;
   - CPF inexistente/inativo não emite token;
   - CPF ativo emite JWT com `sub` UUID, issuer/audience corretos e sem CPF completo;
   - logs não contêm CPF completo nem segredos;
   - conexão PostgreSQL usa TLS verificado.
8. Não expor ainda como rota pública; isso é o Ponto 3.

## Ponto 3 — rotas públicas, authorizer e segunda passagem da plataforma

Objetivo: expor somente o necessário via API Gateway.

No repo `garage-flow-infra-kubernetes/terraform`, a segunda passagem usa:

- `enable_gateway_routes=true`;
- `enable_customer_login_route=true` somente depois da function validada;
- imports/remote state ou variáveis com ARNs da function/authorizer, conforme implementação atual.

Ordem obrigatória:

1. Confirmar function/authorizer válidos no Ponto 2.
2. Gerar plano da plataforma contra o state existente.
3. Esperado: creates de rotas/integrações/authorizer/permissions e possíveis updates estritamente explicáveis; nenhum destroy/recreate de VPC/EKS/NLB.
4. Revisar throttling: login tem throttle global por rota, não por IP; decisão de risco sobre rate limit por IP ainda estava pendente.
5. Confirmar access log sem headers/corpo/CPF completo.
6. Checkpoint separado antes de aplicar.
7. Após apply, validar:
   - login público responde;
   - rota ADMIN rejeita token CUSTOMER/ausente;
   - rota CUSTOMER exige role CUSTOMER;
   - authorizer não vaza detalhes nem CPF;
   - API Gateway alcança NLB/VPC Link interno.

Ainda não há workload aplicação neste ponto; rotas ADMIN/CUSTOMER só serão úteis end-to-end depois do Ponto 4.

## Ponto 4 — workload da aplicação no EKS

Objetivo: deploy da aplicação real em Kubernetes, sem expor diretamente os nodes.

Preparação necessária:

1. Build da imagem da aplicação a partir de `garage-flow` com testes locais conforme projeto.
2. Login/push no ECR criado pela plataforma. O repositório é imutável e scan-on-push; usar tag única/imutável, não `latest` como única referência.
3. Criar/revisar manifests Kubernetes ou mecanismo de deploy definido no repo:
   - namespace de homologação;
   - service account;
   - deployment com resources/requests/limits;
   - service interno compatível com o target group/NLB;
   - secrets externos/CSI ou mecanismo aprovado — ainda pendente;
   - Pod Identity/IRSA e isolamento por namespace — ainda pendente;
   - NetworkPolicies — hardening ainda pendente.
4. Configurar kubeconfig usando a role `garage-flow-platform-deployer`; se o IP público operacional mudou, o endpoint `/32` pode bloquear acesso. Alterar CIDR exige plan/apply e checkpoint.
5. Conferir scan da imagem e vulnerabilidades críticas antes do deploy conforme política do projeto.
6. Deploy em homologação somente após checkpoint.
7. Validar pods ready, logs sem segredos/CPF, probes, conexão TLS com RDS e comunicação pelo NLB/target group.

Não usar kind/teste local como evidência AWS. Para o vídeo, a evidência precisa ser EKS real.

## Ponto 5 — validação end-to-end e evidências

Executar somente depois dos pontos 1–4:

1. Login por CPF ativo gera JWT CUSTOMER.
2. CPF inválido/inexistente/inativo não recebe token e não vaza enumeração.
3. Cliente consegue abrir/consultar somente as próprias OS.
4. Acesso cruzado a OS de outro cliente é negado/404 conforme contrato.
5. Fluxo ADMIN continua funcionando com role ADMIN.
6. Logs de Lambda, authorizer, API Gateway e aplicação não contêm CPF completo, JWT ou segredos.
7. RDS exige TLS (`rds.force_ssl=1`) e aplicação/auth usam CA verificada.
8. Kubernetes mostra pods healthy em EKS real; nodes/addons ativos.
9. API Gateway mostra rotas públicas esperadas e nenhuma rota extra.
10. Observabilidade/Datadog, se usada como evidência, precisa estar instalada/configurada e validada; isso ainda era pendente.
11. Registrar custos aproximados e tempo de janela; créditos são compartilhados.
12. Salvar evidências sanitizadas e atualizar `tasks.md`/documentos somente com fatos comprovados.

Critério mínimo para gravar vídeos:

- infraestrutura AWS real visível;
- fluxo de autenticação real;
- aplicação rodando em EKS real;
- autorização por dono demonstrada;
- logs/observabilidade sanitizados;
- custo/janela documentados.

## Sequência de checkpoints recomendada

1. Checkpoint D1 — permissões IAM do database deployer.
2. Checkpoint D2 — plan/apply RDS e containers de secrets.
3. Checkpoint D3 — escrita de segredos/bootstrap SQL fora do state.
4. Checkpoint A1 — permissões IAM do auth deployer.
5. Checkpoint A2 — plan/apply Lambda/authorizer.
6. Checkpoint P1 — segunda passagem da plataforma com rotas/authorizer.
7. Checkpoint W1 — push de imagem no ECR.
8. Checkpoint W2 — deploy workload Kubernetes.
9. Checkpoint V1 — validação/evidências e janela de gravação.
10. Checkpoints destrutivos separados somente depois dos vídeos.

## Problemas conhecidos/pendências fora dos pontos 1–5

- Hardening final das policies da plataforma;
- eventual migração de inline policies para managed policies por causa do limite de 10.240 bytes;
- Network ACL default aberta, egress open dos nodes e hardening de network policies;
- decisão sobre rate limit por IP no login;
- pipelines CI/CD, environments GitHub, proteção de branches end-to-end e produção;
- Pod Identity/CSI/isolamento de namespaces ainda precisam ser implementados antes do workload;
- Datadog em EKS real ainda pendente;
- teardown/snapshot/retirada ainda não autorizado.

## Última recomendação

Começar pelo **Checkpoint D1**: gerar o plan real do database root usando outputs da plataforma, produzir a policy mínima com Autopilot, revisar permissões ocultas e apresentar somente o diff IAM do `garage-flow-database-deployer` para aprovação. Não aplicar RDS antes de um checkpoint separado com custo e creates exatos.
