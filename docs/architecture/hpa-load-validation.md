# Validação controlada de HPA e capacidade — homologação

**Status**: planejado; ainda não executado no EKS real após o envelope 2–3.
**Data da decisão**: 2026-12-06
**Decisão relacionada**: [ADR-003](adr/003-hpa-capacidade-controlada-homologacao.md)

## Objetivo

Comprovar que o HPA da aplicação escala de 2 para 3 réplicas sob carga controlada e retorna para 2 réplicas após a remoção da carga, sem pods permanentemente pendentes, OOMKills ou restarts anômalos, dentro da capacidade fixa de homologação de dois nodes `t3.small`.

Este documento não comprova elasticidade de nodes. Karpenter ou Cluster Autoscaler exigiriam recorte, autorização e validação separados.

## Premissas da configuração versionada

- Deployment com `replicas: 2` e `memory.request: 512Mi` por pod.
- HPA com `minReplicas: 2`, `maxReplicas: 3`, scale-up de no máximo uma réplica por minuto e janela de estabilização de 120 segundos.
- Rolling update com `maxSurge: 0` e `maxUnavailable: 1` para não exceder temporariamente o envelope de memória.
- Node group atual com dois nodes `t3.small` desejados; não há autoscaler de nodes habilitado.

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
