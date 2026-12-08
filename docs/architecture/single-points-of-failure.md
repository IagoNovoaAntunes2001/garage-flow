# Pontos únicos de falha conhecidos (T050)

Aceites conscientes do contexto acadêmico, com a melhoria correspondente. Os valores de custo devem ser confirmados no
AWS Pricing Calculator antes de qualquer mudança; este documento não fixa preços.

| Ponto | Situação | Risco | Melhoria possível | Custo da melhoria | Decisão |
| --- | --- | --- | --- | --- | --- |
| NAT Gateway único | `single_nat_gateway = true` | falha da AZ do NAT interrompe a saída das subnets privadas (pull de imagem, Datadog, SES/SQS sem endpoint) | um NAT por AZ ou mais endpoints VPC | cobrança por hora de cada NAT adicional e por dados | aceito |
| RDS Single-AZ | `db_multi_az = false` | falha da AZ ou manutenção causa indisponibilidade até o failover manual ou restore | Multi-AZ | aproximadamente dobra o custo da instância | aceito; ver `garage-flow-infra-database/docs/backup-restore.md` |
| Nós mínimos | 2 nós `t3.small`, Cluster Autoscaler até 3 | perda de um nó reduz capacidade; o HPA e o Cluster Autoscaler repõem réplicas e nós, mas não há PodDisruptionBudget | mais nós mínimos ou instâncias maiores | custo contínuo por nó | aceito; elasticidade validada (ADR-007) |
| Cluster/RDS compartilhados | homologação e produção no mesmo cluster/RDS (RFC-004) | falha ou erro afeta os dois ambientes | cluster/RDS separados | duplica a base de custo | aceito |
| Control plane EKS e API Gateway | serviços gerenciados regionais | indisponibilidade regional | multi-região | alto e fora do escopo | aceito |
| Dependência do SES | sandbox, remetente verificado | e-mail em spam, limites de envio | domínio próprio com SPF/DKIM e saída do sandbox | baixo, exige domínio | pendente para produção |

Estes aceites devem aparecer na retrospectiva final de custos (T074) e no PDF de entrega.
