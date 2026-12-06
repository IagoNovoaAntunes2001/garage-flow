# Janela temporaria de demonstracao em AWS

**Status:** estimativa e sequencia historicas usadas para conduzir a janela;
os pontos 1–5 da homologacao temporaria foram executados depois deste plano.
Este documento nao autoriza nova criacao, deploy, alteracao de IAM/billing ou
remocao. Para estado atual e pendencias, usar
`docs/operations/phase-3-requirements-de-para.md` e `docs/operations/phase-3-post-main-handoff.md`.

## Project e Region

O responsavel escolheu o project AWS atualmente conectado para o
Garage Flow e pediu a **mesma selected Region do DossiVerde**. Os
Terraform de `dossiverde-front` e `dossiverde-back` usam `us-east-2`
como Region principal (`us-east-1` no back serve apenas para endpoints
globais de Billing); todos os perfis locais de `~/.aws/config` tambem
apontam para `us-east-2`. Portanto **us-east-2 e o candidato corroborado**.
Antes da primeira mutacao, conferir em AWS Settings > View all projects >
Overview > Additional Info > Region que essa e a selected Region do
project. Nao alterar recursos ou states do DossiVerde.

Consultas somente leitura em `us-east-2` encontraram EKS 1.35, 1.36
e 1.37 em suporte padrao nesta data e RDS PostgreSQL 16.16 com
`db.t4g.micro` e gp3 disponivel. Confirmar as versoes de novo na
selected Region antes do plan; nenhuma delas foi configurada ou criada.

O plano do project conectado e `FREE` e `ACTIVE` (API Free Tier,
somente leitura, 2026-12-04). Saldo remanescente consultado para
dimensionamento, nao registrado aqui por ser compartilhado com outros
projetos. No FREE nao ha spend limit configuravel; esgotar os creditos
ou atingir a validade pode **pausar tambem o DossiVerde**. EKS, RDS,
Lambda, API Gateway, VPC e ECR constam da lista oficial de servicos
suportados, mas isso nao garante quota, IAM nem disponibilidade.

## Estimativa on-demand para video

Hipotese reversivel: **48 horas** de demonstracao, com cenario de
atraso ate **72 horas**; um cluster e um RDS fisicos `env=shared`,
2 nodes EC2 (minimo atual do Terraform), uma NAT, um endpoint privado
de Secrets Manager em duas AZs, um NLB interno e uma API HTTP. Sao
taxas publicas on-demand, **antes de creditos e impostos**. Cotacoes
obtidas da AWS Price List Query API para `us-east-2` (consulta sem
cobranca, em 2026-12-04), sem chamadas Cost Explorer.

| Item principal | Taxa USD e premissa |
| --- | --- |
| EKS standard support | 0.1000/cluster-h; verificar versao ainda suportada |
| EC2 nodes | 2 x t3.small 0.0208/h (default) **ou** 2 x t3.medium 0.0416/h para app + observabilidade; verificar capacidade |
| RDS PostgreSQL Single-AZ db.t4g.micro | 0.0160/h; nao e HA |
| NAT Gateway | 0.0450/h + 0.0450/GB, com IPv4 publico 0.0050/h |
| Secrets Manager interface endpoint | 2 AZ x 0.0100/h + dados processados |
| NLB interno | 0.0225/h + 0.0060/NLCU-h |
| Armazenamento | RDS gp3 20 GB x 0.1150/GB-mes; EBS gp3 hipotetico 40 GB x 0.0800/GB-mes |
| Uso hipotetico adicional | 1 NLCU/h, 2 GB NAT, 1 GB logs a 0.50/GB, 10 mil requests HTTP a 0.000001/request, 6 segredos a 0.40/segredo-mes, 2 GB ECR a 0.10/GB-mes |

Calculo reproduzido com Python `decimal` a partir das taxas acima,
prorrateando GB-mes e segredo-mes por 730 h:

| Janela | 2 t3.small | 2 t3.medium |
| --- | ---: | ---: |
| 48 h | USD 13.43 | USD 15.42 |
| 72 h | USD 19.84 | USD 22.83 |

**Nao sao tetos nem custo completo:** incluem uma premissa minima de
trafego/logs, mas nao snapshots apos a janela, backups fora da franquia,
cross-AZ/saida de dados, CPU credit surplus das instancias T, aumentos
de nodes/HPA, Datadog, testes de carga, consultas extras de segredos,
taxas, servicos de notificacao ou custo de uma janela maior. O
resultado real depende do plan aprovado e da duracao efetiva; usar
monitoramento diario e interromper antes de esgotar creditos compartilhados.
FREE cobre custos ate o saldo aplicavel, **nao significa recursos
gratuitos**. Nao fazer upgrade de plano sem checkpoint proprio.

Fontes: AWS Price List Query API (regiao US East Ohio), [EKS
pricing](https://aws.amazon.com/eks/pricing/), [AWS PrivateLink
pricing](https://aws.amazon.com/privatelink/pricing/), [Free Tier
supported services](https://docs.aws.amazon.com/accounts/latest/reference/supported-services-sign-up-new.html).

## Ordem, riscos e retirada

1. Confirmar selected Region no AWS Settings, project correto, quota
   e saldo FREE compartilhado. Fechar plano de IAM/roles, CIDR de
   acesso ao EKS, role dedicada de bootstrap, backend S3 versionado/cifrado
   com lockfile, keys `shared`/`homologacao`/`producao` e contrato dos quatro
   repos. O desenho exato esta em
   `garage-flow-infra-kubernetes:docs/state-backend-bootstrap.md`.
   **Checkpoint especifico antes de criar backend ou alterar IAM.**
2. Publicar os diffs locais via branches/PRs independentes somente
   apos checkpoints GitHub. Preparar os plans remotos por state e
   revisar create/update/destroy, ownership e custo. **Checkpoint
   antes do primeiro plan autenticado.**
3. Apos aceites individuais, aplicar plataforma (fundacao sem rota
   publica), RDS e segredos; bootstrap SQL/roles e testes de negacao
   de escrita; function/authorizer com bundle CA verificado; segunda
   passagem da plataforma ativando as rotas; workload Kubernetes e
   telemetria. **Um checkpoint por apply e por deploy.**
4. Gravar evidencias somente de homologacao/EKS real: login CPF e
   autorizacao por dono, links opacos, fluxo de OS, notifications/DLQ
   se implementados, logs seguros, observabilidade e custos. Producao
   so com plano/aceite proprio. Nao rotular testes locais/kind como AWS.
5. Depois dos videos, decidir explicitamente reter ou retirar
   recursos: salvar evidencias, inventario/state e snapshot/restauracao;
   remover primeiro workload/rotas/function, depois banco com snapshot
   final e aprovacao de desprotecao, por ultimo EKS/NLB/NAT/endpoints.
   Bucket de state, snapshots, logs, ECR e secrets podem continuar
   cobrando: listar retencao e custo antes de cada remocao. **Cada
   destroy/remocao irreversivel requer confirmacao especifica; esta
   intencao de demo nao e autorizacao antecipada para destroy.**

Impedimentos atuais: o backend S3 existe, foi verificado e os states de
bootstrap foram migrados; as roles iniciais de deploy existem e somente
`garage-flow-platform-deployer` recebeu as permissoes first-apply. RDS,
function, grants, segredos reais, workload, Pod Identity/CSI por namespace,
Datadog, rotas publicas/authorizer e validacao de homologacao ainda faltam.
O custo do backend vazio e minimo (estimado abaixo de USD 0.06 sob 100 MB
e 10 mil escritas/listagens), mas nao e teto. O bundle oficial RDS esta no
zip com hash local fixado, mas ainda nao houve conexao TLS real nem
segredos/grants SQL reais. Os tres providers Terraform exigem
`approved_project_account_id` quando habilitados e usam `allowed_account_ids`
para recusar outro project.

## Evidencia do plan real de plataforma — 2026-12-04

Depois dos Checkpoints 6 e 6.1, o backend local de
`garage-flow-infra-kubernetes/terraform` foi ativado para a key `shared` e o
plan foi executado com credenciais temporarias de
`garage-flow-platform-deployer`, ainda sem apply. Kubernetes `1.37` foi
revalidado como `STANDARD_SUPPORT` em `us-east-2`. O CIDR publico do EKS
usado foi o IP de egresso atual do operador em `/32`, capturado sem imprimir
o valor; o placeholder `203.0.113.1/32` nao esta no plano.

Resultado: **75 creates gerenciados e zero acoes nao-create**. Nao ha rotas
API Gateway, authorizer ou Lambda permission neste primeiro passo. Resumo de
seguranca/custo do plano: endpoint EKS publico restrito a um unico `/32` e
endpoint privado habilitado; logs `api`, `audit` e `authenticator`; node group
ON_DEMAND com desired/min 2 e max 3 em `t3.small`; uma NAT Gateway e um EIP;
um NLB interno; ECR imutavel com scan-on-push; KMS com rotacao; endpoint
interface privado para Secrets Manager; retencoes de logs de 14 e 90 dias.

O JSON continha `0.0.0.0/0` somente em egresso de nodes, rotas padrao para
IGW/NAT e network ACL default gerenciada pelo modulo VPC — nao como CIDR de
acesso publico ao endpoint EKS. Isso continua sendo uma superficie a avaliar
no hardening posterior, mas nao invalida o escopo restrito do endpoint.

Primeiro, o plan falhou por permissoes de data sources ausentes; a correcao
aplicada no Checkpoint 6.1 adicionou apenas leitura de AZs, versao de addons,
parametro publico de AMI EKS e leitura da propria role deployer. O apply dessa
correcao foi **0 added, 2 changed, 0 destroyed**. Nenhum recurso de plataforma
foi criado durante os plans.
