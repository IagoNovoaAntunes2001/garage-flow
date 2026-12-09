# ADR-008: Isolamento lógico compartilhado entre homologação e produção

**Status**: aceito
**Data**: 2026-12-08
**Contexto relacionado**: RFC-004, ADR-005, T041, T048, `docs/operations/phase-3-environment-contract.md`, `docs/operations/cicd.md`

## Contexto

A fase 3 exige fluxo `develop` = homologação e `main` = produção. O projeto roda em conta AWS pessoal/acadêmica com créditos limitados; EKS, RDS, NAT e API Gateway são os principais itens de custo recorrente (ver `docs/architecture/phase-2-aws-cost-estimate.md`).

## Alternativas

| Opção | Isolamento | Custo | Complexidade |
| --- | --- | --- | --- |
| A. Contas/VPCs/clusters/RDS separados por ambiente | Alto | Aproximadamente dobra EKS, RDS e NAT | Alta (states, roles e pipelines duplicados) |
| B. Cluster EKS e instância RDS compartilhados, isolamento lógico | Médio | Base atual | Média |
| C. Ambiente único | Nenhum | Menor | Baixa, mas não atende ao fluxo develop/main |

## Decisão

Adotar a **opção B**:

- um cluster EKS e uma instância RDS físicos, cada um com um único state dono (`garage-flow-infra-kubernetes` e `garage-flow-infra-database`);
- namespaces Kubernetes distintos por ambiente;
- bancos lógicos, roles e credenciais mínimas distintos por ambiente, em segredos separados no Secrets Manager;
- tags `project`/`env` em todos os recursos;
- homologação aplicada automaticamente a partir de `develop`; produção somente a partir de `main`, com environment protegido e aprovação manual;
- o guard `check_plan.py` de cada repositório bloqueia destroy/recreate inesperado de recursos compartilhados.

## Riscos aceitos

- **Raio de impacto compartilhado**: falha do cluster, do RDS (Single-AZ) ou do NAT afeta os dois ambientes.
- **Vizinho ruidoso**: carga em homologação compete por CPU/memória dos mesmos nodes (mitigado por requests/limits, HPA 2–3 e Cluster Autoscaler, ADR-007).
- **Credenciais de infraestrutura compartilhadas**: um operador com acesso ao state tem alcance sobre os dois ambientes.

## Consequências

- Custo mantido no envelope atual.
- Este arranjo é adequado para a entrega acadêmica, **não** para produção real com dados de clientes.

## Gatilhos para revisão

Substituir esta decisão por um ADR novo (opção A) se houver dados reais de clientes, requisito de SLA/compliance, ou orçamento para ambiente separado. Nesse caso reutilizar os módulos Terraform com states e contas distintos, conforme RFC-003.
