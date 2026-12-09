# ADR-003: Escalabilidade de homologação por HPA com envelope de capacidade controlado

**Status**: substituído por ADR-007
**Data**: 2026-12-06
**Contexto relacionado**: T035, T047 e T062 da spec 004, FR-012, `docs/architecture/phase-2-karpenter.md`, `docs/operations/phase-3-requirements-de-para.md`

## Contexto

A homologação da fase 3 usa um cluster EKS compartilhado de baixo custo com dois nodes `t3.small` desejados. Cada `t3.small` possui 2 GiB de memória física antes de reservas do sistema, kubelet, DaemonSets e outros componentes. O Deployment da aplicação reserva 512 MiB por réplica e o HPA estava configurado para escalar de 2 até 4 réplicas.

Na homologação temporária, o HPA reagiu a um pico de CPU durante startup e oscilou 2→4→2. As réplicas extras ficaram pendentes por memória porque não havia autoscaler de nodes. Além disso, a estratégia padrão de rolling update pode criar uma réplica de surge, aumentando temporariamente o consumo reservado para além do teto nominal do HPA.

Foram consideradas alternativas reais:

- **Karpenter**: já foi demonstrado na fase 2 e é a recomendação AWS para elasticidade de nodes, mas exige portar/adaptar Terraform, identidade, controller e manifests para o novo repositório de plataforma, além de novo checkpoint para aplicar e validar no cluster real.
- **Kubernetes Cluster Autoscaler**: encaixa-se no node group gerenciado existente, mas continua exigindo controller e permissões no cluster e é menos flexível que Karpenter.
- **Capacidade fixa com três nodes**: reduz complexidade operacional, mas aumenta continuamente o custo de computação em aproximadamente 50% sobre a base de dois nodes, mesmo sem carga.
- **Nodes maiores**: simplificam o bin packing, mas aumentam o custo contínuo e não resolvem por si só a oscilação do HPA durante startup.
- **Reduzir `memory.request`**: poderia permitir mais réplicas nominais, mas não há métricas suficientes do workload real para fazer isso com segurança; uma redução prematura aumentaria o risco de pressão de memória e eviction.

## Decisão

Para a homologação controlada por custo, a aplicação usará **HPA com envelope de 2 a 3 réplicas** sobre a capacidade fixa atual de dois nodes `t3.small`, sem habilitar Karpenter ou Cluster Autoscaler neste recorte.

A configuração versionada deve:

- limitar `maxReplicas` a 3;
- limitar scale-up a uma réplica adicional por minuto;
- usar janela de estabilização de scale-up de 120 segundos para reduzir reação a picos curtos de startup;
- executar rolling update com `maxSurge: 0` e `maxUnavailable: 1`, evitando réplica temporária acima do envelope de memória;
- manter `memory.request` em 512 MiB até existirem medições suficientes para uma decisão de right-sizing.

Karpenter permanece uma opção arquitetural futura quando elasticidade real de nodes for exigida, especialmente fora da demonstração acadêmica. Essa implementação deve ser tratada em recorte próprio, com Terraform, pipeline, custo, rollback e validação no cluster real.

## Consequências

**Positivas**:

- evita o teto nominal de quatro réplicas que já produziu pods pendentes na capacidade atual;
- reduz o risco de oscilação 2→4 causada por pico curto de CPU no startup;
- mantém o custo fixo de computação da homologação em dois nodes;
- preserva uma demonstração real de HPA 2→3→2 dentro de um envelope de capacidade explícito;
- não introduz controller, IAM ou superfície operacional nova no cluster.

**Negativas/custos aceitos**:

- a homologação não demonstra elasticidade de nodes, apenas escalabilidade horizontal de pods dentro da capacidade provisionada;
- o throughput máximo fica menor que o cenário anterior de quatro réplicas;
- rolling updates podem operar temporariamente com apenas uma réplica disponível quando houver duas réplicas no estado desejado;
- se três réplicas não couberem de forma estável nos dois nodes reais, a decisão deverá ser reavaliada antes de qualquer ampliação;
- Karpenter/Cluster Autoscaler continuam como lacuna arquitetural para um ambiente com elasticidade real de nodes.

**Neutras/operacionais**:

- a validação controlada de carga permanece obrigatória em T047 antes de marcar FR-012 como atendido;
- nenhuma alteração de cluster, IAM ou AWS é autorizada por este ADR; aplicação dos manifests depende de deploy/pipeline ou checkpoint operacional;
- produção não foi deployada e não herda automaticamente esta decisão de capacidade.


## Adendo de validação — 2026-12-07

A validação controlada de carga foi executada em homologação conforme `docs/architecture/hpa-load-validation.md`. O HPA reagiu à CPU sustentada e alterou o desejado de 2 para 3 réplicas, mas a terceira réplica permaneceu `Pending` por memória insuficiente nos dois nodes fixos. Após a remoção da carga, o HPA retornou para 2 réplicas e o Deployment finalizou `2/2` sem OOMKill nem restarts.

Portanto, a decisão de usar envelope 2–3 sem elasticidade de nodes **não comprova escalabilidade útil na capacidade atual** e não deve ser tratada como validada. A alternativa de reduzir `memory.request` continua insegura: os pods chegaram a aproximadamente 396–406 MiB de memória real sob carga, contra request atual de 512 MiB. A decisão de capacidade precisa ser reaberta antes de qualquer nova validação: capacidade fixa adicional, Cluster Autoscaler/Karpenter, nodes maiores ou outro envelope arquitetural.

## Notas de implementação

- Manifests: `k8s/hpa.yaml` e `k8s/deployment.yaml`.
- Plano/critérios de validação: `docs/architecture/hpa-load-validation.md`.
- Evidência operacional anterior: `docs/operations/phase-3-requirements-de-para.md`.
- Referência histórica de Karpenter: `docs/architecture/phase-2-karpenter.md`.
