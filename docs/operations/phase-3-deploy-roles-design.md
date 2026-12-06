# Desenho proposto de roles de deploy — fase 3

**Status:** roles de deploy iniciais criadas e usadas na homologação temporária. As permissões first-apply da plataforma foram exercidas e depois reconciliadas; database/auth também receberam escopos operacionais durante a trilha. Este documento descreve o desenho e decisões incrementais, não o baseline final endurecido. Antes de CI/CD, revisar permissões ampliadas temporárias e migrar/reduzir escopos conforme os aprendizados registrados.

## Problema

A role `garage-flow-state-backend-deployer` é exclusiva do bootstrap. Ela não deve ser expandida para provisionar plataforma, banco ou functions. O backend remoto já existe, mas ainda não há identidades separadas para ler/escrever as chaves de trabalho nem para criar recursos AWS de cada repositório.

## Separação proposta

### 1. Roles de state/deploy iniciais

Criar uma role por boundary Terraform, inicialmente assumida somente pela role operadora aprovada para execução manual controlada:

| Role proposta | State key exclusiva | Uso inicial |
| --- | --- | --- |
| `garage-flow-platform-deployer` | `garage-flow-infra-kubernetes/shared/terraform.tfstate` | plan/apply manual da fundação EKS/VPC/gateway |
| `garage-flow-database-deployer` | `garage-flow-infra-database/shared/terraform.tfstate` | plan/apply manual do RDS/segredos de banco |
| `garage-flow-auth-homologacao-deployer` | `garage-flow-auth-lambda/homologacao/terraform.tfstate` | plan/apply manual da function em homologação |
| `garage-flow-auth-producao-deployer` | `garage-flow-auth-lambda/producao/terraform.tfstate` | somente depois de homologação e checkpoint de produção |

Todas devem ter `max_session_duration=3600`, tags padrão e trust explícita. A trust manual inicial não é o desenho final de CI/CD; GitHub OIDC/environments serão adicionados depois, com audience/branch/environment constraints e aprovação dedicada.

### 2. Permissões de backend por objeto

Cada role recebe acesso somente à própria key e ao respectivo `.tflock`:

- `s3:GetObject`, `s3:PutObject` no objeto de state da boundary;
- `s3:GetObject`, `s3:PutObject`, `s3:DeleteObject` no lockfile correspondente;
- `s3:ListBucket` no bucket de state, idealmente com prefixo do repositório quando compatível com o backend;
- `s3:GetBucketLocation` no bucket de state.

Nenhuma role de trabalho recebe acesso às chaves de bootstrap. Nenhuma recebe delete do objeto de state. Como `terraform_remote_state` lê o objeto inteiro, consumo cross-repo deve ser autorizado explicitamente e minimizado:

| Consumidor | Leitura remota necessária | Motivo |
| --- | --- | --- |
| database | nenhuma inicialmente | rede/subnets podem entrar via outputs da plataforma somente quando existirem; evitar acoplamento antes do primeiro apply |
| auth homologacao/producao | database e platform, somente após esses states existirem | endpoint RDS/security groups e rede/endpoint Secrets Manager |
| platform segunda passagem | auth homologacao | ARNs da function/authorizer para rotas |

Se o acesso a objetos remotos for implementado antes da necessidade real, o desenho falha no princípio de menor privilégio. Portanto as permissões de leitura remota devem ser adicionadas em etapas, não antecipadas sem uso.

### 3. Permissões de provisionamento

Não usar `AdministratorAccess` nem wildcard amplo. As políticas finais devem ser geradas a partir dos plans Terraform reais e revisadas com ferramenta/documentação IAM. Quebra por domínio:

- platform: EC2/VPC/subnets/NAT/IGW/route tables/security groups, EKS/cluster/node groups/add-ons/Pod Identity, ECR, ELB/NLB/listeners/target groups, API Gateway v2/stage/routes/authorizer/VPC Link, CloudWatch Logs necessários e IAM restrito para roles de serviço;
- database: RDS instance/subnet group/parameter group, security groups, Secrets Manager secrets/versions/resource policies, KMS apenas se aprovado, CloudWatch/backup necessários e IAM restrito;
- auth: Lambda function/role/policy/logs/security groups, Secrets Manager read/write apenas dos secrets de auth, eventualmente API Gateway invoke permission se ficar no state de auth.

`iam:PassRole` deve ser explícito por ARN de role de serviço e, quando aplicável, com `iam:PassedToService`. `iam:CreateRole`, `PutRolePolicy`, `AttachRolePolicy` e equivalentes são ações de escalonamento e precisam de fronteiras por nome/path. Não reutilizar a role operadora gerenciada nem alterar suas políticas.

### 4. Sequência segura

1. Implementar Terraform local das roles/policies em root próprio de IAM ou na plataforma bootstrapada, sem aplicar.
2. Gerar plan autenticado somente após checkpoint IAM.
3. Criar inicialmente apenas roles de state/deploy, ainda sem provisionar workloads.
4. Validar `sts:AssumeRole`, acesso somente à key esperada e negação de acesso às demais keys.
5. Só então permitir o primeiro plan autenticado da plataforma com a role `garage-flow-platform-deployer`.
6. Antes de cada apply, revisar plan salvo e permissões realmente usadas; reduzir política se houver excesso evidente.

## Evidência de implementação inicial — 2026-12-04

Após checkpoint específico, a policy da role de bootstrap recebeu a futura
key `bootstrap-deploy-access` em um único update. O root
`bootstrap/deploy-access` criou exatamente 6 recursos: três roles manuais
(`platform`, `database`, `auth-homologacao`) e três inline policies de state.
Produção permaneceu desativada. O state do root foi migrado para a chave
remota documentada com backup prévio.

Verificação sem imprimir account ID/ARN confirmou trust exato da role
operadora, sessão máxima de 3600s, uma inline policy por role, somente 5
ações S3 de state/lock por role, nenhuma ação não-S3, nenhum `iam:PassRole`
e nenhum resource wildcard. Essas roles ainda **não** permitem provisionar
EKS/RDS/Lambda/API Gateway; essas permissões exigem checkpoint posterior.

## Preparação das permissões da plataforma — 2026-12-04

Um plan autenticado somente leitura da fundação gerou 75 creates gerenciados,
sem ações não-create. `iam-policy-autopilot` 0.4.0 produziu a baseline
determinística; ela foi revisada antes de ser transformada em configuração.
Foram preparadas duas inline policies adicionais para
`garage-flow-platform-deployer`, ainda desligadas por
`enable_platform_provisioning=false`:

- `garage-flow-platform-services-first-apply`, baseline de rede/serviços;
- `garage-flow-platform-control-first-apply`, controles IAM/KMS/CloudWatch.

A revisão reduziu o risco IAM: `iam:PassRole` ficou limitado aos prefixos das
roles criadas pelo módulo EKS e ao serviço EKS; criação/alteração de roles e
policies ficou limitada a prefixos nomeados do cluster; ações de usuários,
MFA, SAML, OIDC e certificados foram omitidas. Ainda assim há wildcards de
control plane em API Gateway/EC2/EKS/ELB/KMS/CloudWatch porque os recursos
não existem antes do primeiro apply. Detalhes e riscos residuais estão em
`garage-flow-infra-kubernetes:docs/platform-policy-generation.md`.

Validação local e somente leitura: templates parseadas, Access Analyzer sem
findings, Terraform fmt/validate válidos e plan do root `deploy-access` com
exatamente duas inline policies a criar, sem update/delete. O plan final também
dependeu de corrigir a derivação do ARN da role operadora: `sts:GetCallerIdentity`
não preserva o path IAM gerenciado; `iam:GetRole` precisa ser usado.

Depois do Checkpoint 6, o apply ficou exatamente nesse escopo: **2 added,
0 changed, 0 destroyed**. A verificação confirmou igualdade entre os documentos
vivos e as templates, três inline policies em `garage-flow-platform-deployer`
e nenhuma permissão adicional nas roles de database/auth. Essas permissões
ainda não foram usadas para provisionar a plataforma.

## Decisões pendentes para checkpoint

- Se as roles manuais iniciais serão criadas em um root `bootstrap/deploy-access` separado ou no root de plataforma; preferência inicial: root separado para não misturar ownership de plataforma com IAM de deploy.
- Nomes finais e path IAM, preferindo path `/garage-flow/` se permitido pelo project.
- Se GitHub OIDC será preparado já no primeiro desenho ou somente após validação manual; preferência: preparar documentação agora, criar depois.
- Escopo exato de leitura cross-state, adicionado somente quando o consumidor existir.

## Critério de pronto local

- Terraform fmt/validate offline e plan desabilitado sem credenciais.
- Lista de ações revisada contra AWS Service Authorization Reference.
- Nenhum account ID/secret em arquivo versionado.
- Documentação de rollback: remover roles/policies somente com plan revisado; não alterar a role operadora gerenciada.
