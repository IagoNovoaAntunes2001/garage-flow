# ADR-007: Cluster Autoscaler para capacidade elástica controlada da homologação

**Status**: aceito e validado em homologação
**Data**: 2026-12-07
**Contexto relacionado**: ADR-003, T035, T047 e T062 da spec 004, FR-012, `docs/architecture/hpa-load-validation.md`, `garage-flow-infra-kubernetes:docs/cluster-autoscaler.md`

## Contexto

A ADR-003 limitou a homologação a um HPA de 2–3 réplicas sobre dois nodes fixos `t3.small`, sem Cluster Autoscaler nem Karpenter. A validação controlada de carga executada em 2026-12-07 mostrou que o HPA reagiu corretamente e escalou 2→3 por CPU sustentada, mas a terceira réplica permaneceu `Pending` porque nenhum dos dois nodes tinha memória alocável suficiente para o request de 512 MiB.

A aritmética observada foi objetiva: cada node tinha aproximadamente 1433,6 MiB alocáveis e cerca de 1022 MiB já reservados, restando aproximadamente 411,6 MiB; a terceira réplica exigia 512 MiB. Ao mesmo tempo, a memória real dos pods chegou a aproximadamente 396–406 MiB sob carga, tornando insegura a redução automática de `memory.request` apenas para forçar scheduling.

Foram reavaliadas alternativas reais:

- **Capacidade fixa com três nodes `t3.small`**: solução simples e previsível, estimada em aproximadamente US$ 16,78/mês adicionais em preço público on-demand, mas cobra continuamente e não demonstra elasticidade de nodes.
- **Nodes maiores, como dois `t3.medium`**: aumentariam o custo contínuo em aproximadamente US$ 30,37/mês sobre a base atual, seriam mais caros que três `t3.small` e não demonstrariam elasticidade de nodes.
- **Karpenter**: fornece provisionamento flexível e consolidado, mas exige portar/redesenhar controller, IAM, NodePool/NodeClass, AMI/descoberta e operação a partir de artefatos legados do monorepo. É mais capacidade de engenharia do que o envelope único 2–3 exige agora.
- **EKS Auto Mode**: delega mais operação à AWS e usa Karpenter gerenciado, mas adiciona taxa de gerenciamento, APIs/modelo operacional diferentes e migração arquitetural ampla para um cluster já existente.
- **Aumento manual/temporário do node group só durante a validação**: custo marginal, mas depende de intervenção manual e não representa o estado permanente da arquitetura.
- **Reduzir `memory.request`**: não oferece margem segura com os dados observados e aumentaria o risco de pressão/eviction por memória.

## Decisão

A homologação usará **Kubernetes Cluster Autoscaler sobre o managed node group existente**, preservando o envelope de capacidade `min=2`, `desired=2`, `max=3` e o HPA da aplicação em `minReplicas=2`, `maxReplicas=3`.

A decisão preserva as proteções já adotadas para a aplicação:

- `memory.request` permanece em 512 MiB até existir evidência suficiente para right-sizing;
- rolling update permanece sem surge neste envelope;
- scale-up do HPA permanece limitado a uma réplica adicional por minuto com estabilização de 120 segundos.

A implementação deve usar EKS Pod Identity para o service account `kube-system/cluster-autoscaler`, sem chaves AWS estáticas. A política IAM do controller deve seguir a recomendação AWS de menor privilégio, restringindo as ações de mutação de capacidade aos Auto Scaling Groups marcados para este cluster. A instalação do controller será feita por Helm com versão compatível com o minor do cluster e permanece separada do apply Terraform por checkpoint operacional.

Esta ADR substitui a ADR-003 na parte que aceitava a ausência de elasticidade de nodes como estado final da homologação. Karpenter ou EKS Auto Mode podem ser reavaliados no futuro para produção ou para necessidades de computação mais diversas, mas não são o caminho selecionado para este recorte.

## Consequências

**Positivas**:

- transforma o `max=3` já existente no node group em capacidade efetivamente utilizável sob demanda;
- evita o custo contínuo de um terceiro node fixo quando não há carga;
- demonstra elasticidade real: HPA escala pods e Cluster Autoscaler provê node quando o pod fica `Pending`;
- reutiliza o managed node group existente e sua descoberta automática por tags, sem redesenhar a seleção de instâncias;
- é arquiteturalmente menos complexo que portar Karpenter para um envelope composto por um único tipo `t3.small`;
- preserva o request de memória com margem observada em vez de mascarar o problema por right-sizing prematuro.

**Negativas/custos aceitos**:

- introduz um controller cluster-wide, RBAC, IAM/Pod Identity e uma nova superfície operacional;
- o scale-up da terceira réplica deixa de ser imediato e passa a depender do tempo de provisionamento/join do terceiro node;
- scale-down pode ser atrasado ou bloqueado por pods de sistema, exigindo observação na validação;
- a imagem pública `registry.k8s.io` passa a ser uma dependência de supply chain até existir mirror/pull-through cache;
- em carga contínua, o custo converge para o mesmo custo de um terceiro node fixo; a economia existe apenas quando a capacidade extra permanece desligada.

**Neutras/operacionais**:

- o apply Terraform, a concessão incremental de permissões da role deployer, a instalação Helm e a repetição da carga exigem checkpoints separados;
- a validação controlada no cluster real foi repetida e aprovada em 2026-12-07; T047 e FR-012 passam a ser tratados como atendidos em homologação, enquanto T035 permanece parcial apenas pelos demais escopos de extração/hardening/runners/CI;
- produção não foi deployada e não herda automaticamente esta decisão;
- o desenho não autoriza aumento de `max` acima de 3 nem uso de Spot, Karpenter ou nodes maiores.

## Notas de implementação

- Terraform/IAM/Pod Identity: `garage-flow-infra-kubernetes:terraform/cluster-autoscaler.tf`.
- Helm values versionados: `garage-flow-infra-kubernetes:kubernetes/cluster-autoscaler/values.yaml`.
- Runbook/custos/critérios: `garage-flow-infra-kubernetes:docs/cluster-autoscaler.md`.
- Permissões incrementais planejadas da role deployer: `garage-flow-infra-kubernetes:bootstrap/deploy-access/policies/platform-cluster-autoscaler-w3.json.tpl`, intencionalmente create/update/read; rollback/delete exige revisão separada.
- Evidência da reprovação anterior: `docs/architecture/hpa-load-validation.md`.

## Resultado da validação operacional

Em 2026-12-07, após concessão W3, apply Terraform controlado e instalação Helm, a validação de carga demonstrou o fluxo completo: HPA `2→3` por CPU sustentada, réplica inicialmente `Pending` por memória, Cluster Autoscaler alterando o ASG de 2 para 3 às 17:10:07Z, terceiro node `Ready`, terceira réplica `1/1` sem intervenção manual, retorno do HPA para 2 réplicas e remoção automática do node extra. O estado final foi aplicação `2/2`, 2 nodes `Ready` e ASG `desired=2`, sem OOMKill, cadeia de restarts ou erros de autorização. Evidência sanitizada: `docs/architecture/hpa-load-validation.md` e `garage-flow-infra-kubernetes:docs/cluster-autoscaler.md`.
