# Inventário e desenho dos quatro repositórios

**Data**: 2026-12-03
**Estado**: reconciliado em 2026-12-04; os quatro repositórios existem, mas os três repositórios novos ainda contêm apenas README inicial. A estratégia de infraestrutura é reprovisionamento greenfield.

## Repositórios atuais

**Atualização 2026-12-04:** os quatro repositórios existem e são públicos: `garage-flow`, `garage-flow-auth-lambda`, `garage-flow-infra-kubernetes` e `garage-flow-infra-database`. Nos três repositórios novos há apenas README inicial; branches `main`/`develop` existem, mas proteções e colaborador `soat-architecture` continuam pendentes. A afirmação histórica abaixo, escrita em 2026-12-03 antes da criação dos repositórios, ficou superada:

> Somente `IagoNovoaAntunes2001/garage-flow` foi encontrado. Não foram encontrados repositórios separados para Lambda, infraestrutura Kubernetes ou banco.

## Nomes-alvo propostos

Os nomes podem ser ajustados antes da criação, mas serão usados nas tarefas:

| Repositório | Papel | Origem no monorepo atual |
| --- | --- | --- |
| `garage-flow-auth-lambda` | functions serverless do projeto: autenticação CPF/JWT e notificações serverless (decisão confirmada 2026-12-03) | `infra/authorizer/handler.py` como referência de validação JWT; autenticação CPF e notificações serão majoritariamente novas |
| `garage-flow-infra-kubernetes` | VPC, EKS, nodes/Karpenter, ECR, API Gateway, NLB/VPC Link, runners/integrações de plataforma | `infra/main.tf` (VPC/EKS/ECR), `infra/gateway.tf`, `infra/karpenter.tf`, partes de `infra/codebuild*.tf`, `k8s/karpenter/` |
| `garage-flow-infra-database` | RDS PostgreSQL, subnet/security groups de banco, segredos de banco, backup/parameterização e guardrails | partes de `infra/main.tf`, `infra/application-secrets.tf`, `infra/codebuild-database.tf`, `infra/scripts/check_database_plan.py` |
| `garage-flow` | aplicação Kotlin/Spring Boot, Dockerfile, compose, testes, manifests de workload Kubernetes, documentação de API e instrumentação | todo o código `src/`, `Dockerfile`, `docker-compose.yml`, `build.gradle`, `k8s/deployment.yaml`, `service.yaml`, `hpa.yaml`, docs de domínio/API |

## Contratos entre repositórios

### `garage-flow-infra-kubernetes` → demais

Produzir/exportar com segurança:

- VPC ID, subnets privadas e security groups necessários;
- nome/endpoint do cluster EKS;
- repositório ECR;
- API Gateway ID/endpoint e integrações disponíveis;
- informações de nodes/Karpenter e roles de deploy.

### `garage-flow-infra-database` → Lambda e aplicação

Produzir/exportar:

- endpoint/porta/database do RDS;
- security group do banco;
- ARN dos segredos de credenciais de aplicação/leitura;
- política de acesso mínimo para workloads autorizados.

### `garage-flow-auth-lambda` → plataforma/aplicação

Produzir/exportar:

- ARN/nome da function de autenticação CPF;
- contrato do endpoint de login, claims JWT e regras de erro;
- issuer/audience/chaves ou segredos esperados pela aplicação e authorizer.

### `garage-flow` → plataforma

Produzir/consumir:

- imagem Docker no ECR;
- manifests de Deployment/Service/HPA;
- endpoints e contratos OpenAPI;
- métricas/logs/traces conforme spec 003;
- necessidades de secrets/configmaps documentadas.

## Divisão inicial dos arquivos atuais

### Mover/copiar para `garage-flow-auth-lambda`

- nova implementação de autenticação CPF;
- evolução do authorizer JWT do gateway (aceitando CUSTOMER além de ADMIN, conforme decisão confirmada de arquitetura gateway + lambda authorizer);
- nova implementação de notificações serverless (consumo de eventos + envio via serviço de email gerenciado);
- testes unitários/integrados;
- empacotamento das functions;
- Terraform específico das functions, fila/barramento de eventos e serviço de email, ou módulo próprio;
- CI/CD de teste/build/deploy.

Não mover simplesmente `infra/authorizer/handler.py` como solução final: ele valida apenas JWT ADMIN e não atende ao requisito de login por CPF — mas ele é a base de evolução para o authorizer que validará os tokens gerados pela function de autenticação.

### Mover/copiar para `garage-flow-infra-kubernetes`

- `infra/main.tf`: VPC, EKS, ECR e segurança de nodes;
- `infra/gateway.tf`: API Gateway, NLB, VPC Link e authorizer/rotas, ajustado ao novo fluxo;
- `infra/karpenter.tf` e `k8s/karpenter/`;
- runners/plan/apply de plataforma;
- outputs consumidos pelos demais repos.

### Mover/copiar para `garage-flow-infra-database`

- recursos RDS de `infra/main.tf`;
- segurança/secrets de banco em `infra/application-secrets.tf`;
- guardrails e runners de banco;
- documentação de backup/retenção/remoção;
- migrations **não** devem sair da aplicação, salvo decisão contrária documentada; elas continuam sendo aplicadas pela aplicação/Flyway.

### Manter em `garage-flow`

- `src/`, `build.gradle`, `settings.gradle`, `gradle/`;
- `Dockerfile`, `.dockerignore`, `docker-compose.yml`;
- manifests de workload `k8s/deployment.yaml`, `service.yaml`, `hpa.yaml`, config/runtime/secrets de aplicação;
- `docs/api`, `docs/ddd`, documentação central da arquitetura quando couber;
- specs de produto/observabilidade e workflows de aplicação.

## Riscos de separação/reprovisionamento

0. **Duplicação entre repositórios/states** — restrição confirmada pelo responsável: nenhum recurso ou conteúdo pode ficar duplicado. Cada recurso Terraform passa a existir em exatamente um state; código/config migrados saem do monorepo após validação. A janela de transição deve ser mínima e rastreada por tarefa.
1. **Terraform state**: a infraestrutura antiga foi removida e não há backup aproveitável confirmado do state monolítico. Copiar arquivos sem entender essa condição faria o Terraform tentar criar recursos como se fossem novos — o que passa a ser intencional no greenfield, mas exige inventário documental, backends novos, prevenção de conflitos de nomes e plan sem destruição inesperada após o provisionamento. Nenhum `state mv`/importação do state antigo deve ser assumido.
2. **Dependência circular**: banco precisa de VPC; Lambda precisa de banco e gateway; aplicação precisa de banco/gateway/cluster. Os outputs/inputs precisam de ordem explícita.
3. **Segredos**: `document_value` contém documento completo; tokens e logs não devem expor CPF. Chaves JWT e banco precisam ficar fora de código/state legível.
4. **Homologação/produção**: separar totalmente cluster/RDS duplicaria custo. Alternativa econômica: mesmo cluster/RDS físico com namespaces/bancos lógicos separados; precisa decisão explícita porque reduz isolamento.
5. **Histórico Git**: criar repos novos por cópia perde histórico granular; filtrar histórico preserva, mas aumenta complexidade e risco de carregar arquivos antigos. Recomendação inicial: repos novos limpos com referência ao commit de origem, salvo exigência contrária.
