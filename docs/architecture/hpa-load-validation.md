# Validação controlada de HPA e capacidade — homologação

**Status**: validação inicial executada em 2026-12-07 e reprovada sobre a capacidade fixa de dois nodes; validação posterior com Cluster Autoscaler executada e **aprovada** na mesma data.
**Data da decisão**: 2026-12-06
**Decisão relacionada**: [ADR-003](adr/003-hpa-capacidade-controlada-homologacao.md), substituída pela [ADR-007](adr/007-cluster-autoscaler-capacidade-homologacao.md)

## Objetivo

Comprovar que o HPA da aplicação escala de 2 para 3 réplicas sob carga controlada e retorna para 2 réplicas após a remoção da carga, sem pods permanentemente pendentes, OOMKills ou restarts anômalos.

A primeira execução deste documento avaliou a capacidade fixa de dois nodes `t3.small` e reprovou esse desenho. A execução posterior, registrada ao final, avaliou o desenho corrigido com Cluster Autoscaler no managed node group `min=2 max=3` e comprovou elasticidade controlada de nodes.

## Premissas da configuração versionada

- Deployment com `replicas: 2` e `memory.request: 512Mi` por pod.
- HPA com `minReplicas: 2`, `maxReplicas: 3`, scale-up de no máximo uma réplica por minuto e janela de estabilização de 120 segundos.
- Rolling update com `maxSurge: 0` e `maxUnavailable: 1` para não exceder temporariamente o envelope de memória.
- Na validação inicial, node group com dois nodes `t3.small` desejados e nenhum autoscaler de nodes habilitado; na validação final, mesmo envelope `min=2 desired=2 max=3` com Cluster Autoscaler instalado.

## Antes de executar

1. Confirmar checkpoint explícito para operação no cluster real. Somente leitura não é suficiente porque a validação cria carga e pode alterar o número de réplicas.
2. Confirmar que os manifests aplicados contêm o envelope 2–3 e a estratégia sem surge. Não presumir que o merge em `develop` já aplicou as mudanças: o CD real ainda não existe.
3. Registrar versão/digest da imagem, horário, node group, quantidade de nodes e estado inicial do HPA.
4. Verificar ausência de rollout em andamento. A validação de carga não deve ser misturada com deploy, porque rolling update muda temporariamente a distribuição dos pods.

## Procedimento resumido

1. Capturar baseline por pelo menos cinco minutos:
   - HPA em 2 réplicas desejadas;
   - Deployment 2/2 pronto;
   - pods distribuídos e sem restarts novos;
   - uso de CPU/memória estável.
2. Gerar carga controlada e reversível por pelo menos cinco minutos. A carga deve ser suficiente para manter CPU acima do target de 70%, não apenas produzir um pico curto de startup.
3. Observar HPA, pods e nodes continuamente. Registrar quando o HPA recomendar/criar a terceira réplica.
4. Manter a terceira réplica por alguns minutos depois de pronta e registrar CPU, memória, restarts e eventos relevantes.
5. Remover a carga e aguardar a janela de scale-down. Registrar retorno para 2 réplicas e estado final 2/2.
6. Sanitizar evidências antes de versionar ou anexar ao relatório final: remover account IDs, endpoints internos, IPs, nomes de instância e qualquer dado de clientes/cargas de teste.

## Critérios de aceite

A validação só deve ser considerada aprovada se todos os itens forem verdadeiros:

- HPA sai de 2 e alcança no máximo 3 réplicas;
- a terceira réplica fica `Ready` sem ficar permanentemente `Pending` por memória;
- não há OOMKill nem cadeia de restarts causada pela carga;
- não há necessidade de intervenção manual em nodes;
- após remover a carga, o HPA retorna para 2 réplicas e o Deployment termina 2/2;
- eventos e métricas usados como evidência não expõem dados sensíveis.

## Critérios de reprovação e ação esperada

- Se a terceira réplica ficar pendente por memória, não reduzir `memory.request` automaticamente. Reabrir a decisão de capacidade e escolher entre capacidade fixa adicional, Karpenter/Cluster Autoscaler ou right-sizing com métricas.
- Se o HPA oscilar por picos de startup fora do período de carga, revisar a janela de estabilização e separar evidência de startup da evidência de carga real.
- Se o rollout sem surge causar indisponibilidade inaceitável, revisar a decisão de capacidade antes de reintroduzir surge.

## Evidência histórica que motivou este plano

Na homologação temporária de 2026-12-06, o HPA oscilou 2→4→2 durante o aquecimento por pico de CPU de startup. As réplicas extras ficaram pendentes por memória porque o cluster tinha dois nodes `t3.small` e nenhum autoscaler de nodes. O Deployment depois estabilizou em 2/2. Essa evidência comprova que o HPA reagiu, mas não comprova escalabilidade útil dentro da capacidade provisionada.

## Evidência de validação em homologação — 2026-12-07

**Resultado:** reprovado para o envelope 2–3 sobre a capacidade fixa atual de dois nodes `t3.small`. O HPA reagiu corretamente à carga e criou a terceira réplica desejada, mas ela ficou `Pending` por memória insuficiente nos dois nodes. A validação comprova o controle de HPA, mas não comprova escalabilidade útil dentro da capacidade provisionada.

### Método executado

- Baseline read-only por aproximadamente cinco minutos antes da carga: Deployment `2/2`, HPA em 2 réplicas, CPU em torno de `1%/70%`, memória em torno de `72%/125%`, sem restarts.
- Carga HTTP sintética gerada dentro do cluster por pod temporário restrito, usando a mesma imagem imutável da aplicação, sem secrets da aplicação montados, com NetworkPolicy temporária de egresso limitada ao Service/Pod network interno na porta de management.
- Endpoint usado: `GET /actuator/prometheus` na porta interna de management. O endpoint é operacional, não consulta dados de negócio e não aciona integrações externas.
- Janela efetiva de carga: aproximadamente 14:58:31Z–15:06:31Z, com 16 workers HTTP. Houve um falso início de menos de um minuto contra `/v3/api-docs`, interrompido ao constatar que esse endpoint está desabilitado na configuração atual; a janela válida acima é a que sustentou a evidência.
- Recursos temporários de carga foram removidos às 15:07:24Z. Nenhuma réplica foi escalada manualmente e nenhum node ou recurso AWS foi alterado.

### Observações durante a carga

- O HPA passou a reportar CPU acima do target: `304%/70%` na primeira leitura alta e depois aproximadamente `111%–120%/70%` durante a janela estabilizada; memória ficou em torno de `77%–78%/125%`.
- Evento de scale-up por volta de 15:00:32Z: `New size: 3; reason: cpu resource utilization (percentage of request) above target`.
- A terceira réplica foi criada, mas permaneceu `Pending`. Evento do scheduler: `0/2 nodes are available: 2 Insufficient memory ... No preemption victims found for incoming pod`.
- Não houve OOMKill nem restarts nos pods da aplicação durante a validação.
- A aritmética de scheduling já indicava a falha: cada node tinha aproximadamente `1433.6Mi` de memória alocável e cerca de `1022Mi` reservados antes do gerador, restando `411.6Mi`; a réplica adicional exige `512Mi` de request, portanto faltavam cerca de `100Mi` mesmo sem considerar o pequeno request do gerador temporário.
- A memória real dos pods chegou a aproximadamente `396–406Mi` sob carga. Isso reforça que reduzir `memory.request` abaixo de `512Mi` não é uma decisão segura com as evidências atuais.

### Retorno após remover a carga

- Após o fim da carga, o uso de CPU caiu para a faixa de `1%–2%/70%` no HPA.
- Por volta de 15:11:35Z, o HPA executou scale-down: `New size: 2; reason: All metrics below target`.
- A réplica que estava `Pending` foi removida pelo controle normal do Deployment/ReplicaSet, sem intervenção manual.
- Estado final conferido às 15:13:08Z: rollout completo, Deployment `2/2`, dois pods `Running`, `0` restarts, HPA em 2 réplicas, CPU `1%/70%` e memória `78%/125%`.
- Pod e NetworkPolicy temporários não existiam mais ao final da verificação.

### Conclusão operacional da capacidade fixa

A primeira validação reprovou o desenho “HPA 2–3 sem elasticidade de nodes” na capacidade fixa anterior. Naquele momento, FR-012/T047 não podiam ser marcados como atendidos e a decisão precisava ser reaberta entre capacidade fixa adicional, Cluster Autoscaler/Karpenter, nodes maiores ou outro envelope arquitetural. A redução de `memory.request` continuou rejeitada. Essa conclusão histórica foi superada pela validação com Cluster Autoscaler registrada ao final deste documento.

## Decisão posterior — 2026-12-07

A análise de capacidade/custos escolheu **Cluster Autoscaler sobre o managed node group existente** como caminho recomendado, preservando `min=2 desired=2 max=3` e o HPA 2–3. A decisão está registrada na [ADR-007](adr/007-cluster-autoscaler-capacidade-homologacao.md). A implementação foi versionada, aplicada e instalada a partir de `garage-flow-infra-kubernetes` em 2026-12-07.

A validação histórica acima continua sendo a evidência de que a capacidade fixa anterior era insuficiente. A validação final foi executada somente após:

1. concessão revisada das permissões incrementais da role deployer;
2. apply autorizado da role/Pod Identity do Cluster Autoscaler;
3. instalação autorizada do controller via Helm;
4. verificação de logs/descoberta sem erros;
5. nova autorização explícita para gerar carga real.

## Validação com Cluster Autoscaler em homologação — 2026-12-07

**Resultado: aprovado.** O envelope HPA 2–3 combinado ao Cluster Autoscaler no managed node group `min=2 max=3` demonstrou scale-up útil, disponibilização automática da terceira réplica e retorno automático ao baseline de 2 réplicas/2 nodes.

### Implantação validada antes da carga

- Permissão incremental W3 aplicada no bootstrap com **2 added, 0 changed, 0 destroyed**.
- Role IAM, política inline e EKS Pod Identity do autoscaler aplicadas na plataforma com **3 added, 0 changed, 0 destroyed**.
- Associação Pod Identity criada para `kube-system/cluster-autoscaler`; trust restrita ao cluster, namespace e service account esperados.
- Helm release `cluster-autoscaler` revisão 1 instalada em `kube-system`, chart `9.61.0`, imagem `v1.37.0`, Deployment `1/1`.
- Antes da carga, logs mostraram líder eleito, descoberta do node group, `No unschedulable pods`, node group já em min size e nenhum erro IAM/`AccessDenied`/`Unauthorized`.

### Método executado

- Baseline de cinco minutos, 16:56–17:02Z: aplicação `2/2`, HPA em 2 réplicas, CPU em torno de `1%/70%`, memória em torno de `88%/125%`, pods sem restarts e 2 nodes `Ready`.
- Carga HTTP sintética contra `GET /actuator/prometheus` na porta interna de management, por pod temporário restrito e NetworkPolicy temporária, sem dados de negócio nem integrações externas.
- O primeiro gerador ficou throttled pelo próprio CPU limit de `250m` e não sustentou o target. Às 17:06:54Z somente esse pod temporário foi recriado com CPU limit de `500m`; não houve alteração manual em aplicação, nodes, ASG ou Terraform.
- Janela efetiva de carga forte: aproximadamente 17:07–17:12Z, superior a cinco minutos, com 16 workers. O gerador permaneceu próximo de `490–499m`; os dois pods iniciais da aplicação chegaram aproximadamente a `232–266m` de CPU e `461–473Mi` de memória.

### Scale-up e provisionamento do terceiro node

- Por volta de 17:09:55Z, o HPA executou scale-up `2→3` por CPU acima do target.
- A terceira réplica ficou inicialmente `Pending` com `0/2 nodes are available: 2 Insufficient memory`, reproduzindo a restrição da capacidade fixa.
- Às 17:10:07Z, o Cluster Autoscaler reconheceu o pod unschedulable e executou `Scale-up: setting group size ... size=3`; o desired do Auto Scaling Group passou de 2 para 3 sem intervenção manual.
- Às 17:10:47Z, o terceiro node já estava `Ready` e a réplica estava `ContainerCreating`.
- Às 17:12:08Z, a terceira réplica estava `1/1 Running`. Os três pods da aplicação estavam sem restarts; a nova réplica usava aproximadamente `335Mi` de memória durante a inicialização.
- Não houve OOMKill, cadeia de restarts nem intervenção manual em nodes.

### Remoção da carga e retorno ao baseline

- Às 17:12:35Z, o orquestrador temporário removeu pod e NetworkPolicy de carga. O encerramento ocorreu antes do timeout interno do pod recriado porque o script conservou o deadline da primeira tentativa; ainda assim, a janela efetiva forte excedeu cinco minutos e foi suficiente para o gatilho. Ambos os recursos temporários foram confirmados como `NotFound`.
- Às 17:18:27Z, o HPA retornou para 2 réplicas desejadas por `All metrics below target`; o Deployment ficou `2/2`.
- Entre 17:20 e 17:28Z, os logs mostraram o terceiro node como `unneeded` por mais de dez minutos, conforme as janelas configuradas.
- Às 17:28:22Z, o controller registrou `Scale-down: removing empty node`; o desired do ASG voltou a 2 às 17:28:32Z.
- Às 17:35:14Z, o objeto Node saiu do inventário Kubernetes. Estado final: Deployment `2/2`, HPA `2/2`, CPU `1%/70%`, memória `91%/125%`, dois pods `Running` com `0` restarts, 2 nodes `Ready`, ASG `desired=2` e 2 instâncias `InService`.
- Não houve erros de autorização nos logs do Cluster Autoscaler durante scale-up/scale-down.

### Conclusão final

A validação final aprova a elasticidade controlada de homologação: o HPA escala a aplicação, o Cluster Autoscaler cria somente a capacidade necessária para a terceira réplica e remove o node extra após o fim da demanda. T047 e FR-012 passam a ser considerados atendidos em homologação. T035 permanece parcial somente pelos demais escopos de extração/hardening/runners/CI, não pela capacidade do cluster.
