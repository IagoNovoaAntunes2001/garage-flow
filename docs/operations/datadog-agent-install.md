# Datadog Agent no Kubernetes — instalação autorizada

**Status em 2026-12-07:** os artefatos foram instalados e validados no EKS real `garage-flow-shared` com chart `3.279.0`, Agent/Cluster Agent `7.84.6` e `clusterName=garage-flow-shared`. A validação anterior em kind permanece histórica; o cluster kind `garage-flow-obs` foi parado temporariamente para evitar ruído/custo e colisão de identidade. A execução dos comandos deste documento em qualquer cluster continua sendo ação externa e exige autorização explícita do responsável imediatamente antes da execução.

## Versões revisadas e fixadas

| Componente | Versão | Onde está fixada |
| --- | --- | --- |
| Helm chart `datadog` | `3.279.0` | comando de instalação deste documento |
| Datadog Agent / Cluster Agent | `7.84.6` | tag padrão revisada do chart `3.279.0` |
| Java tracer por Admission Controller | `v1.69.1` | `k8s/deployment.yaml` |
| Endpoint OpenMetrics | pod, porta `8081` | `k8s/deployment.yaml` |

Não usar `latest` como identificação final de imagem, tracer ou versão de release. A versão `dev` dos manifests serve apenas como default local/versionado; o pipeline de deploy substitui `tags.datadoghq.com/version` e `APP_VERSION` pela tag real da imagem.

## Escopo da configuração

`k8s/datadog/values.yaml` ativa somente a coleta mínima para a validação inicial:

- métricas Kubernetes essenciais via `kubernetes_state_core`, incluindo mapeamento controlado das labels `tags.datadoghq.com/env|service|version` de Deployment/HPA para as tags `env/service/version`;
- eventos Kubernetes filtrados para falhas relevantes de pods/nós;
- logs somente de containers explicitamente anotados — `containerCollectAll` permanece `false`;
- APM por TCP usando o Service local `datadog-agent.datadog.svc.cluster.local:8126`, sem hostPort e sem `hostPath` no workload;
- Admission Controller opt-in por label, com `mutateUnlabelled: false` e `failurePolicy: Ignore`;
- OpenMetrics somente na lista aprovada em `k8s/deployment.yaml`, com limite de 2000 métricas por scrape.

Ficam desativados nesta configuração mínima: process agent, live containers, orchestrator explorer, coleta de metadados de imagens, eventos de ciclo de vida de containers, Remote Configuration — inclusive a chave preferencial de nível superior do chart — Datadog Operator, CSPM/CWS, métricas de Secrets/ConfigMaps e metrics provider/cluster autoscaling. Isso reduz custo, cardinalidade, exposição de metadados sensíveis, superfície de controle remoto e permissões desnecessárias. O kube-state-metrics legado do chart também permanece desativado porque `kubernetes_state_core` já é usado. O chart `3.279.0` habilita Operator e Remote Configuration por padrão; por isso os valores `datadog.operator.enabled=false` e `remoteConfiguration.enabled=false` são obrigatórios e cobertos pela validação estática.

## Permissões cluster-wide — autorização obrigatória

A instalação não é restrita ao namespace `datadog`. O chart cria recursos com alcance de cluster, incluindo, conforme o chart revisado:

- `DaemonSet` do node Agent em todos os nós elegíveis;
- `ClusterRole`/`ClusterRoleBinding` para leitura de pods, nós, serviços, endpoints, eventos e recursos Kubernetes necessários ao `kubernetes_state_core`;
- Cluster Agent e webhooks de Admission Controller capazes de mutar pods que tenham `admission.datadoghq.com/enabled: "true"`;
- montagem de sockets/volumes do host necessários à coleta de logs e APM.

Por isso, a instalação precisa ser autorizada por quem responde pelo cluster e pela conta Datadog. Não executar em cluster compartilhado, de produção ou com recursos DossiVerde sem validação explícita. Esta configuração não altera objetos existentes do DossiVerde, mas a conta Datadog é compartilhada e toda consulta/artefato do Garage Flow deve manter `project:garage-flow`, `service:garage-flow` e o prefixo `Garage Flow —` quando aplicável.

## Preparação do segredo — nunca versionar valor real

`k8s/datadog/secret.example.yaml` documenta apenas o nome da chave esperada: `api-key`. O secret real deve ser criado externamente. Para reduzir exposição no histórico do shell, ler o valor interativamente:

```sh
kubectl create namespace datadog --dry-run=client -o yaml | kubectl apply -f -
read -r -s -p "Datadog API key: " DATADOG_API_KEY
printf '\n'
kubectl -n datadog create secret generic datadog-credentials \
  --from-literal=api-key="$DATADOG_API_KEY" \
  --dry-run=client -o yaml | kubectl apply -f -
unset DATADOG_API_KEY
```

Se o secret já existir, o comando acima o substitui pelo valor informado; confirmar antes de executar em ambiente compartilhado. Não copiar o secret para arquivos, Terraform, GitHub Actions ou saída de logs. O arquivo de exemplo não deve ser aplicado com o placeholder.

## Comando de instalação — somente após autorização

Pré-requisitos: `kubectl` autenticado no cluster correto, `helm` instalado, workload do Garage Flow já implantado ou implantável, e autorização registrada pelo responsável.

```sh
helm upgrade --install datadog-agent datadog \
  --repo https://helm.datadoghq.com \
  --version 3.279.0 \
  --namespace datadog \
  --create-namespace \
  --values k8s/datadog/values.yaml \
  --wait \
  --timeout 10m
```

Para homologação, os artefatos atuais usam `env:homologacao`. Antes de qualquer uso em produção, revisar e alterar deliberadamente `tags.datadoghq.com/env`, `APP_ENV` e `datadog.tags` para `producao`; não reutilizar a configuração de homologação sem revisão.


## Adaptação necessária no EKS real

No EKS, duas correções operacionais foram necessárias em 2026-12-07:

1. o security group dos nodes precisa aceitar TCP `8000` originado do security group do plano de controle/cluster para que os webhooks do Admission Controller sejam chamados; essa regra está versionada no repositório `garage-flow-infra-kubernetes` atrás do opt-in `enable_datadog_admission_networking`;
2. o modo `socket` injetaria um volume `hostPath` no pod da aplicação, incompatível com o PodSecurity `restricted` do namespace `homologacao`. Por isso a configuração aprovada usa `clusterAgent.admissionController.configMode: service`. O Service `datadog-agent` já usa `internalTrafficPolicy=Local`, e a NetworkPolicy `allow-datadog-apm-egress` libera somente TCP `8126` para os pods do Agent ou o CIDR de Services.

Essa escolha evita enfraquecer PodSecurity e também evita instalar o CSI driver Datadog, que executa um DaemonSet privilegiado. O modo `csi` pode ser reavaliado no futuro se houver necessidade de Unix Domain Socket e orçamento operacional para o driver.

## Adaptação somente para kind/minikube locais

Em clusters locais sem certificado kubelet confiável, como kind/minikube, a validação pode exigir `--set datadog.kubelet.tlsVerify=false` no comando Helm. Essa opção é somente uma adaptação local descartável e **não** está em `k8s/datadog/values.yaml`; não usá-la em EKS ou outro ambiente real sem revisão de segurança. O kind também não possui o metrics-server do EKS, portanto `kubernetes_state.hpa.desired_replicas` pode permanecer `0` mesmo com o HPA correto.

## Verificação operacional após instalação autorizada

Estes comandos são somente leitura e servem para a validação de T029, quando autorizada:

```sh
kubectl get pods -n datadog -o wide
kubectl rollout status deployment/datadog-agent-cluster-agent -n datadog --timeout=5m
kubectl get daemonset -n datadog
kubectl describe pod -l app=garage-flow
kubectl get pod -l app=garage-flow -o jsonpath='{.items[*].spec.initContainers[*].name}'
kubectl get pod -l app=garage-flow -o jsonpath='{.items[*].spec.containers[?(@.name=="backend")].env}'
```

Evidências esperadas no workload:

- `tags.datadoghq.com/env|service|version` presentes no metadata do Deployment, no template do pod e no metadata do HPA, com `version` igual à tag real da imagem após renderização do deploy;
- init containers de injeção do Datadog/Java criados pelo Admission Controller;
- `DD_ENV=homologacao`, `DD_SERVICE=garage-flow`, `DD_VERSION` igual à tag real da imagem;
- `DD_AGENT_HOST=datadog-agent.datadog.svc.cluster.local` no modo `service` aprovado para EKS;
- `DD_LOGS_INJECTION=true` já presente no manifest;
- somente `x-correlation-id` mapeado como `correlation_id` por `DD_TRACE_REQUEST_HEADER_TAGS` e `DD_TRACE_RESPONSE_HEADER_TAGS`.

Não registrar em evidências valores de segredos, documentos, tokens, e-mails ou identificadores de OS/cliente.

## Comando de remoção — somente após autorização

A remoção também é ação externa. Revisar o que será removido antes de executar:

```sh
helm uninstall datadog-agent --namespace datadog
kubectl delete secret datadog-credentials -n datadog --ignore-not-found
kubectl get clusterrole,clusterrolebinding,mutatingwebhookconfiguration,validatingwebhookconfiguration | grep -i datadog || true
```

Se restarem webhooks ou RBAC criados pela release e claramente identificados como pertencentes a ela, removê-los individualmente após revisão. Não apagar recursos Datadog/DossiVerde preexistentes nem usar comandos amplos de limpeza. A remoção do namespace pode ser feita depois de confirmar que ele não contém outros recursos:

```sh
kubectl delete namespace datadog --ignore-not-found
```

Para desligar apenas a instrumentação do Garage Flow sem remover o agente, remover a label `admission.datadoghq.com/enabled` do template do Deployment e reiniciar o rollout em uma mudança autorizada. A configuração atual usa `failurePolicy: Ignore`, portanto indisponibilidade do webhook não deve bloquear a criação de pods.

## Segurança do endpoint operacional

Aplicação e scraping se separam assim:

- porta pública da aplicação: `8080` / Service `80` / NodePort `30080`;
- porta de management: `8081` / Service `8081` / NodePort `30081`, exclusiva para probes, health check interno do NLB e scraping dentro do cluster/VPC;
- `/actuator/prometheus` responde somente na porta de management;
- o API Gateway continua encaminhando apenas para a porta pública do backend e não possui rota/integração dedicada para `/actuator/prometheus`; se a rota `$default` encaminhar esse caminho como desconhecido, a aplicação responde `404` porque Actuator não escuta na porta pública;
- a porta `30081` não deve ser liberada para a internet ou CIDRs administrativos amplos. O desenho Terraform permite tráfego somente entre o security group do NLB interno e os nós do EKS.
