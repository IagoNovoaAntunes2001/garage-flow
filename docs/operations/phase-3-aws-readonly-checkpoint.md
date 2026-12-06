# Checkpoint AWS somente leitura — 2026-12-04

**Escolha do responsavel:** usar o project atualmente conectado para o
reprovisionamento greenfield do Garage Flow, mesmo sendo diferente do
project original da fase 2. A autorizacao cobriu somente login/leitura;
nao autoriza alteracoes de permissoes, billing, recursos ou state.

## Evidencias sem identificadores sensiveis

- Sessao AWS ativa com role; identidade do project conectado nao coincide
  com a identidade original da fase 2. Nenhum identificador foi impresso
  ou registrado neste documento.
- API Free Tier `GetAccountPlanState`: plano `FREE`, status `ACTIVE`,
  no mesmo project da sessao. A consulta do estado do plano nao tem custo
  segundo a FAQ da AWS sobre Free Tier.
- Spend limit em AWS Settings e recurso disponivel somente no plano
  `PAID`; portanto nao se aplica ao plano FREE atual. Nao houve alteracao
  de plano nem billing. A validade/credito restante nao foi consultada.
- O responsavel especificou a **mesma Region do DossiVerde** para a
  demonstracao. Os Terraform locais de `dossiverde-front` e
  `dossiverde-back`, assim como `~/.aws/config`, indicam `us-east-2`
  para os workloads; `us-east-1` no back e so para Billing global.
  `us-east-2` e candidato corroborado, **nao** prova da selected Region
  no AWS Settings > View all projects > Overview > Additional Info > Region.
- Inventario somente leitura limitado ao prefixo/tag Garage Flow em
  `us-east-2`: zero EKS, RDS, ECR, Lambda, HTTP API, EC2 nao terminada
  e recursos com `project=garage-flow`. Outras functions/APIs existem
  no project e nao foram descritas, alteradas nem incluidas no inventario
  Garage Flow. Ausencia nessa Region candidata nao prova ausencia em
  outra Region nem substitui plan com state real.
- A lista oficial de servicos disponiveis para o plano FREE inclui EKS,
  RDS, API Gateway, Lambda, ECR e VPC; isso **nao** comprova quotas,
  disponibilidade na selected Region, custos, capacidade nem permissao
  de criacao para o project.
- O responsavel pretende reter a infraestrutura apenas durante a
  gravacao dos videos. A estimativa e a ordem de subida/retirada sem
  autorizacao antecipada de apply/destroy estao em
  `docs/operations/phase-3-temporary-demo-plan.md`.
- Simulacao IAM somente leitura para o backend proposto: a role operadora
  gerenciada atualmente assumida nao tem as acoes S3 necessarias; acoes IAM
  basicas de criar role/policy foram simuladas como permitidas. A role tem
  caminho gerenciado e nao sera alterada. Por isso o desenho local passou a
  exigir uma role dedicada, temporaria e estritamente escopada ao backend,
  sujeita a checkpoint IAM proprio. Nenhuma role, policy ou trust foi criada.

Nenhum `terraform plan` autenticado, IAM write, upgrade do plano,
criacao de budget/backend, deploy ou apply foi executado. Antes de
estimar custos regionais e propor o proximo checkpoint, confirmar
selected Region em AWS Settings; antes de criar recursos, revisar
estimativa, backend/state, ownership e risco de pausas do plano FREE.

Fontes publicas: [Free Tier FAQs](https://aws.amazon.com/free/free-tier-faqs/),
[servicos suportados no plano FREE](https://docs.aws.amazon.com/accounts/latest/reference/supported-services-sign-up-new.html)
e [spend limits](https://docs.aws.amazon.com/accounts/latest/reference/create-spend-limit.html).
