# Gap analysis da fase 3 — estado atual versus enunciado

**Data**: 2026-12-03
**Base local**: `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow`
**Base remota consultada**: `IagoNovoaAntunes2001/garage-flow`

## Legenda

- **Atendido**: evidência atual parece suficiente, ainda sujeita a validação final.
- **Parcial**: existe base, mas falta parte obrigatória.
- **Ausente**: não foi encontrado.
- **Planejado**: já existe spec/plano, mas implementação não concluída.

## Reconciliação operacional de 2026-12-04

- Os quatro repositórios já existem e são públicos; os três novos têm apenas README inicial, sem proteção de branches e sem `soat-architecture` confirmado.
- O PR #35 integrou a spec 003 em `develop`; a validação Datadog/Kubernetes permanece limitada a kind local e não deve ser tratada como EKS/AWS.
- Não foi encontrado backup local do Terraform state antigo no diretório documentado; a leitura de metadados do bucket original a partir do projeto AWS atualmente acessível não permitiu confirmar objeto/versões. A estratégia vigente é reprovisionamento greenfield.
- Inventário somente leitura em `us-east-2` do projeto AWS atualmente acessível não encontrou EKS, RDS, EC2 não terminada ou ECR do Garage Flow. Recursos Lambda/API Gateway existentes pertencem ao DossiVerde e estão fora de escopo.

A matriz abaixo permanece como fotografia da análise original de 2026-12-03; onde conflitar com esta reconciliação, a reconciliação prevalece.

## Matriz de conformidade original de 2026-12-03

| Requisito oficial | PDF | Estado | Evidência atual | Lacuna/ação |
| --- | --- | --- | --- | --- |
| API Gateway para controle/roteamento | 2–3 | Parcial | `infra/gateway.tf` provisiona HTTP API, VPC Link, NLB interno, rotas admin protegidas e `$default` | Integrar fluxo de autenticação CPF e rotas de cliente; revisar exposição de endpoints operacionais |
| Proteger rotas sensíveis com autenticação via CPF | 2 | Ausente/parcial | Rotas admin usam JWT ADMIN; tracking/aprovação usam token de cliente próprio | Definir quais rotas serão de cliente, emitir aceitar JWT CUSTOMER e aplicar autorização por dono |
| Function valida CPF | 2 | Parcial | `Document`/CPF já valida formato/dígitos no domínio Kotlin | Criar validação na Lambda, sem depender da aplicação no caminho de login |
| Function consulta existência/status do cliente | 2 | Parcial | `customers` possui `document_value` e `active`; repositório Kotlin sabe buscar por documento | Lambda precisa acesso seguro ao banco/segredos e consulta read-only |
| Function gera/devolve JWT válido | 3 | Parcial | aplicação emite JWT para administrador; Lambda authorizer atual apenas valida JWT ADMIN | Criar issuer serverless para customer JWT e adaptar validação/autorização |
| Quatro repositórios separados | 3 | Ausente | `gh repo list` encontrou apenas `garage-flow` | Criar repositórios novos e migrar conteúdo sem perder rastreabilidade |
| CI/CD em cada repositório | 3 | Parcial | `.github/workflows/ci.yml` compila/testa aplicação, Lambda authorizer, Terraform guardrails e faz deploy condicional na `main` | Criar pipelines independentes nos quatro repos; separar responsabilidades |
| Deploy automático homologação e produção | 3 | Parcial/ausente | Deploy AWS só em push na `main`, condicionado a variáveis; não há pipeline de homologação na `develop` | Definir ambientes/pipeline `develop`=homologação e `main`=produção ou equivalente |
| Branch main/master protegida | 3 | Atendido no repo atual | `main` e `develop` protegidas; enforce admins true; checks `build` e `branch-policy`; sem force push/deletion | Replicar proteção nos três novos repos e validar configuração final |
| Uso obrigatório de PR | 3 | Atendido no repo atual | workflow `branch-policy` e proteção de branches | Replicar nos novos repos; considerar exigir revisão humana se houver mais de um mantenedor |
| Banco gerenciado | 3 | Atendido/parcial | RDS PostgreSQL privado no Terraform; validação anterior PostgreSQL 16.13 | Separar Terraform/state sem recriar instância; decidir isolamento homolog/prod |
| Cluster Kubernetes escalável | 3 | Atendido/parcial | EKS, HPA com envelope 2–3 na homologação, nodes/Karpenter opcionais | Validar carga controlada no EKS e manter escalabilidade/custos documentados |
| Terraform provisionando infra | 3 | Atendido/parcial | `infra/` contém VPC/EKS/RDS/ECR/API Gateway/Lambda/CodeBuild/Karpenter | Dividir em estados/repos conforme enunciado sem destruir recursos |
| Datadog/New Relic | 3 | Planejado | Spec 003 criada; conta `dossiverde` escolhida inicialmente com guardrails | Implementar coleta, dashboards, alertas e evidências |
| Latência de APIs | 3 | Planejado/parcial | aplicação mede duração em log, mas não exporta métricas para Datadog | Implementar métricas/tracing e dashboard |
| CPU/memória Kubernetes | 3 | Planejado/parcial | HPA usa métricas do cluster; nada aparece no Datadog | Instalar/configurar Agent após autorização |
| Healthchecks e uptime | 3 | Parcial | Actuator health/probes e target group health já existem | Expor visibilidade/alertas no Datadog sem publicar actuator |
| Alertas para falhas de OS | 3 | Planejado | contrato em `specs/003.../contracts/alerts.md` | Implementar métricas/monitores/runbooks |
| Logs JSON com correlação | 4 | Parcial | `X-Correlation-ID` existe, mas log final pode perder MDC e saída é texto | Corrigir T006 da spec 003 e validar JSON |
| Dashboard volume diário OS | 4 | Planejado | contrato de métricas/dashboards criado | Implementar métrica e dashboard |
| Dashboard tempo médio por status | 4 | Parcial/planejado | endpoint admin calcula tempo médio sob consulta; não há série temporal Datadog | Implementar métricas por status e dashboard |
| Dashboard erros/falhas integrações | 4 | Planejado | contratos criados | Implementar métricas/monitores/dashboard |
| Diagrama de componentes | 4 | Parcial | `docs/architecture/` contém contexto, monólito, proposta fase 2 | Atualizar para nuvem/APIs/banco/monitoramento da fase 3 e distribuir por repo |
| Diagrama de sequência autenticação e abertura OS | 4 | Parcial | `docs/architecture/sequences.md` existe | Criar fluxo específico CPF/Lambda/JWT/abertura de OS |
| RFCs | 4 | Ausente | menções soltas, sem série formal | Criar RFCs para nuvem, separação de repos, autenticação, observabilidade/custos |
| ADRs | 4 | Parcial/ausente | investigações da fase 2, mas não série formal de ADRs | Criar ADRs permanentes: arquitetura, HPA, autenticação, monorepo→multi-repo, observabilidade |
| Justificativa formal do banco/modelo relacional/ER | 4 | Parcial/ausente | docs DDD e migrations existem; não há ER formal nem justificativa completa | Criar documento e diagrama ER das 15 tabelas atuais + ajustes fase 3 |
| README por repositório | 4–5 | Parcial | README atual cobre app/infra monolítica | Criar README específico em cada um dos quatro repos |
| Swagger/Postman | 5 | Parcial | `docs/api/openapi.json` e README existem | Atualizar para fluxos CPF/protegidos e linkar nos repos aplicáveis |
| Vídeo até 15 minutos | 5 | Ausente | existe roteiro da fase 2 somente | Criar roteiro/gravação/upload da fase 3 |
| PDF final no portal | 5 | Ausente | template da fase 2 existe | Criar PDF único com links e evidências |
| Usuário `soat-architecture` em todos os repos | 5 | Ausente/pendente | consulta atual lista apenas `IagoNovoaAntunes2001` como colaborador do repo atual | Criar repos e adicionar/confirmar usuário em todos |
| Serverless para notificações | 2 | Decidido/ausente | enunciado menciona no desafio; aplicação usa outbox SMTP/Mailpit em `status_notifications` | DECISÃO CONFIRMADA: implementar notificações serverless (fila/eventos + function + serviço de email gerenciado) no repo de functions |

## Fatos relevantes verificados

- Repositório atual é público: `https://github.com/IagoNovoaAntunes2001/garage-flow`.
- `main` e `develop` são protegidas com checks `build` e `branch-policy`.
- Deploy atual depende de variáveis `AWS_DEPLOY_ENABLED`, runners CodeBuild e environments `aws*`; não há deploy automático em `develop`.
- Terraform atual usa estado único `garage-flow/terraform.tfstate`. Separar por cópia simples causaria risco de recriação; será obrigatório backup e migração de state.
- A Lambda atual em `infra/authorizer/handler.py` é apenas authorizer de JWT ADMIN, não fluxo de autenticação por CPF.
- O banco atual guarda `document_value` completo para CPF/CNPJ. O desenho da fase 3 precisa avaliar minimização/criptografia/pesquisa segura antes de expor esse dado a Lambda ou tokens.
- O enunciado menciona serverless para autenticação e notificações. DECISÃO CONFIRMADA em 2026-12-03: notificações serão implementadas como serverless de fato, no mesmo repositório das functions.
