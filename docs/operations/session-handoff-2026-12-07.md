# Handoff de sessão — Garage Flow fase 3

**Data:** 2026-12-07  
**Motivo:** continuar em nova sessão sem depender do contexto anterior.  
**Escopo permitido:** somente os quatro repositórios Garage Flow abaixo. Não tocar em DossiVerde nem `IdeaProjects/tech-challenge`.

Repositórios:

- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow`
- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-auth-lambda`
- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-infra-kubernetes`
- `/Users/yasminramosnovoa/AndroidStudioProjects/garage-flow-infra-database`

---

## 1. Estado atual mais importante

### Notificações serverless — concluídas e validadas

T080 foi concluída e documentada. Não refazer essa validação.

- Workload em homologação: `2/2` saudável.
- `NOTIFICATIONS_ENABLED=true` no ConfigMap vivo.
- Fila principal SQS vazia.
- DLQ contém **5 mensagens inválidas** usadas na validação de retry/redrive.
- Não fazer redrive dessas mensagens; os destinatários são inválidos propositalmente.
- DynamoDB de idempotência registrou eventos `SENT`/`FAILED`.
- SES verificado para `iago.novoa.antunes@gmail.com`.
- Usuário confirmou recebimento do e-mail `IN_DIAGNOSIS`; caiu/foi encontrado em spam porque remetente Gmail via SES não tem alinhamento SPF/DKIM.
- Para produção, usar domínio próprio autenticado e considerar saída do sandbox SES.
- Endpoint VPC interface para SQS foi criado e mantido por decisão do usuário; possui custo contínuo pequeno.
- Evidência documentada em `docs/operations/notifications.md` já mergeada.

### Limpeza da validação de notificações

- Admin temporário `notification-validation-admin` foi desativado.
- Pod SQL temporário foi removido.
- Arquivos temporários/renderizados locais usados na validação foram removidos.
- Nenhum destroy/teardown foi executado.

### Estado Git/GitHub em `garage-flow`

- `develop` está em `d8817a8` ou posterior.
- Branch local atual quando este handoff foi gerado: `docs/phase3-remaining-gaps-handoff`.
- Commit dessa branch: `71ba508 docs: adicionar handoff das lacunas restantes`.
- PR aberto e CLEAN: https://github.com/IagoNovoaAntunes2001/garage-flow/pull/51
- PR antigo/desatualizado e BEHIND: https://github.com/IagoNovoaAntunes2001/garage-flow/pull/44
- O PR #51 ainda **não foi mergeado** porque não houve autorização explícita de merge.
- O PR #44 provavelmente deve ser fechado como substituído ou atualizado, mas isso exige decisão do usuário.

### Estado Kubernetes/AWS observado por último

Cluster:

- EKS `garage-flow-shared`, região `us-east-2`.
- 2 nodes `t3.small`, ambos `Ready`.
- Sem autoscaler de nodes comprovado/habilitado.

Deployment/imagem:

- Deployment `garage-flow`: `2/2` pronto.
- Imagem viva: `192813646576.dkr.ecr.us-east-2.amazonaws.com/garage-flow-shared@sha256:5acbbf4206469487e5bc94eb6cb76cce170cc125dab77a883e867a122721d12a`
- Requests/limits do container:
  - requests: CPU `250m`, memória `512Mi`
  - limits: CPU `1`, memória `1Gi`

HPA vivo:

- `minReplicas=2`
- `maxReplicas=3`
- CPU target `averageUtilization=70`
- memória target `averageUtilization=125`
- scale-up: máximo 1 pod/minuto, estabilização 120s
- scale-down percentual agressivo conforme manifesto vivo
- Última leitura: CPU `1%/70%`, memória `70%/125%`, 2 réplicas
- Pods sem restarts na última leitura.

Notificações:

- fila principal: `https://sqs.us-east-2.amazonaws.com/192813646576/garage-flow-homologacao-status-notifications.fifo`
- DLQ: `https://sqs.us-east-2.amazonaws.com/192813646576/garage-flow-homologacao-status-notifications-dlq.fifo`
- última leitura da DLQ: 5 mensagens visíveis
- tabela DynamoDB: `garage-flow-homologacao-notification-idempotency`
- Lambda: `garage-flow-homologacao-status-notifications`
- endpoint SQS: `vpce-0bda04acd0e089744`

Outros identificadores úteis:

- RDS: `garage-flow-shared-postgres.cxqsmeccy62i.us-east-2.rds.amazonaws.com`
- API Gateway: `https://r59jwsdf38.execute-api.us-east-2.amazonaws.com/`
- ECR: `192813646576.dkr.ecr.us-east-2.amazonaws.com/garage-flow-shared`
- state backend bucket: `garage-flow-tfstate-65bffaaaac8a-us-east-2`

---

## 2. Acesso e credenciais — não imprimir segredos

A identidade AWS ampla vista por último era `AccountFullAccessRole`, mas ela não deve virar caminho permanente. Sempre preferir as roles deployer quando houver operação de plataforma.

Arquivos locais úteis, se ainda existirem:

- kubeconfig temporário: `/tmp/gf-kubeconfig`
- script de assume role: `/tmp/aws-assume-platform-deployer.sh`
- script de export da sessão AWS: `/tmp/aws-login-export-env.sh`

Não imprimir o conteúdo desses arquivos se contiverem credenciais. Usar apenas `source`.

Reidratar acesso Kubernetes:

```bash
source /tmp/aws-assume-platform-deployer.sh
aws eks update-kubeconfig \
  --name garage-flow-shared \
  --region us-east-2 \
  --kubeconfig /tmp/gf-kubeconfig
export KUBECONFIG=/tmp/gf-kubeconfig
```

Se o script não existir ou a sessão tiver expirado:

1. autenticar novamente com `aws login` com o usuário;
2. recriar o assume-role para `arn:aws:iam::192813646576:role/garage-flow-platform-deployer`;
3. não gravar credenciais em arquivo de repositório.

Verificações read-only úteis:

```bash
kubectl get deploy,hpa,pods -n homologacao -l app=garage-flow
kubectl get hpa garage-flow -n homologacao -o yaml
kubectl top pods -n homologacao
kubectl get nodes -o wide
```

---

## 3. Tarefa ativa ao final da sessão: validação HPA/capacidade

A sessão anterior tinha acabado de iniciar a **Prioridade 1 — validação controlada de HPA/capacidade**.

O que já foi feito:

- leitura de `docs/architecture/hpa-load-validation.md`;
- leitura da ADR-003;
- preflight read-only inicial;
- captura do estado acima.

O que **não** foi feito:

- nenhuma carga foi gerada;
- nenhum pod/job de teste foi criado;
- nenhuma NetworkPolicy foi alterada para carga;
- nenhuma réplica foi escalada manualmente;
- nenhuma mutação AWS/cluster ocorreu nessa etapa.

### Objetivo da validação

Comprovar se o envelope atual realmente demonstra:

- escala `2 → 3` sob carga controlada;
- terceira réplica `Ready` sem ficar permanentemente `Pending`;
- sem OOMKill nem cadeia de restarts;
- retorno `3 → 2` após remover carga;
- estado final `2/2`.

Arquivos obrigatórios antes de continuar:

- `docs/architecture/hpa-load-validation.md`
- `docs/architecture/adr/003-hpa-capacidade-controlada-homologacao.md`
- `k8s/hpa.yaml`
- `k8s/deployment.yaml`

### Atenção importante sobre o HPA

A memória target está `125%`, então o gatilho prático de scale-up provavelmente será CPU (`70%`). Como CPU request é `250m`, é preciso sustentar mais de aproximadamente `175m` de CPU média por pod, não apenas um pico curto.

Baseline recente: CPU muito baixa (`1%`), memória em torno de `70%`.

### Caminho recomendado de carga

Ainda não há decisão implementada. Antes de escolher, revisar o objetivo: validar HPA/capacidade, não medir throughput formal da API.

Opções a avaliar na próxima sessão:

1. **Gerador HTTP temporário dentro do cluster**
   - mais representativo;
   - exige pod temporário e NetworkPolicy controlada;
   - precisa escolher endpoint seguro e sem dados reais;
   - cuidado para não misturar com custo/chamadas externas.

2. **Carga CPU controlada dentro dos pods existentes**
   - menos representativa funcionalmente;
   - não exige tráfego externo nem NetworkPolicy nova;
   - deve ser explicitamente autorizada;
   - precisa ser reversível por timeout;
   - pode afetar probes se mal controlada.

Não executar nenhuma das duas sem checkpoint explícito do usuário, porque ambas criam carga real no cluster.

### Procedimento seguro sugerido

1. Confirmar que não há rollout em andamento.
2. Capturar baseline por pelo menos 5 minutos:
   - HPA;
   - pods;
   - `kubectl top pods`;
   - nodes;
   - eventos recentes.
3. Executar carga controlada por pelo menos 5 minutos.
4. Observar continuamente:
   - HPA recomendando/criando réplica 3;
   - terceiro pod `Pending` vs `Ready`;
   - memória/CPU;
   - restarts/OOM;
   - eventos.
5. Manter a terceira réplica alguns minutos após `Ready`.
6. Remover carga.
7. Aguardar scale-down para 2 e estado final `2/2`.
8. Registrar evidência sanitizada.
9. Só então atualizar T035/T047/FR-012 por PR.

### Critérios de reprovação

- Terceira réplica permanentemente `Pending` por memória.
- OOMKill ou cadeia de restarts.
- Necessidade de intervenção manual em nodes.
- HPA oscilando fora do período de carga.
- Não retornar para 2 réplicas.

Se reprovar, não reduzir `memory.request` automaticamente. Reabrir decisão entre right-sizing, capacidade fixa adicional, Karpenter ou Cluster Autoscaler.

---

## 4. Próximas lacunas depois do HPA

Ordem recomendada, já registrada no PR #51:

1. HPA/capacidade.
2. Datadog/observabilidade real no EKS.
3. CI/CD automatizado por repositório.
4. Preparação de produção/SES com domínio próprio.
5. Limpeza arquitetural e entrega final.

### Datadog

Ainda não há coleta real no EKS. Antes de mexer:

- revisar spec 003 e `observability/datadog/`;
- perguntar ao usuário se Datadog será usado de fato;
- definir como a API key será armazenada sem expor valor;
- planejar namespace, NetworkPolicy e custo;
- não abrir egresso amplo sem justificativa.

### CI/CD

Atualmente deploys/applies foram manuais/checkpointados.

Próximo desenho deve cobrir:

- pipeline de homologação em `develop`;
- promoção controlada para `main`/produção;
- build/push da imagem;
- empacotamento/publicação da Lambda;
- Terraform plan/apply com aprovação;
- uso de roles deployer/OIDC, sem credenciais amplas persistentes.

### Produção/SES

Antes de produção:

- domínio próprio autenticado;
- SPF/DKIM alinhados;
- avaliar saída do sandbox SES;
- revisar custos de endpoint VPC, NAT, RDS, nodes, logs e Datadog;
- repetir validação com dados sintéticos controlados.

---

## 5. Restrições operacionais obrigatórias

1. Não executar `terraform destroy`, teardown, remoção de proteções ou deleção de recursos sem autorização explícita.
2. Não fazer force push, rewrite de histórico ou exclusão de branches sem autorização.
3. Não mergear PR sem autorização explícita do usuário.
4. Não usar a role ampla como solução permanente se houver role deployer adequada.
5. Não imprimir secrets, senhas, JWTs, CPF/documentos completos ou corpo integral de e-mails.
6. Antes de qualquer Terraform apply, salvar/revisar plano com `add/change/destroy`.
7. Não aplicar mudanças de produção.
8. Não alterar nem apagar DLQ sem aprovação.
9. Não tocar em DossiVerde nem `IdeaProjects/tech-challenge`.
10. Não assumir que PR mergeado foi aplicado no cluster: CD real ainda não existe.

---

## 6. Primeiros comandos para retomar

```bash
cd /Users/yasminramosnovoa/AndroidStudioProjects/garage-flow
git status
git branch --show-current
gh pr list --state open --limit 20
```

Conferir o handoff de longo prazo já aberto em PR:

```bash
gh pr view 51 --web
```

Ou ler localmente:

```bash
sed -n '1,260p' docs/operations/phase-3-remaining-gaps-handoff.md
```

Se for continuar o HPA:

```bash
export KUBECONFIG=/tmp/gf-kubeconfig
kubectl get deploy,hpa,pods -n homologacao -l app=garage-flow
kubectl top pods -n homologacao
kubectl get nodes -o wide
kubectl get hpa garage-flow -n homologacao -o yaml
```

---

## 7. Decisões que ainda dependem do usuário

1. Mergear ou não o PR #51.
2. Fechar/atualizar o PR #44 como substituído.
3. Autorizar explicitamente a geração de carga para validação HPA.
4. Escolher/abordar método de carga: HTTP realista vs CPU controlada.
5. Confirmar se Datadog será usado e como o secret será fornecido.
6. Definir prioridade real entre Datadog e CI/CD se o prazo estiver curto.
7. Definir domínio/remetente de produção e estratégia SES.
8. Decidir futuro das 5 mensagens inválidas preservadas na DLQ.

---

## 8. Estado deste arquivo

Este arquivo é um handoff local de continuidade. Ele ainda não foi revisado nem mergeado. O handoff estrutural de longo prazo está no PR #51:

https://github.com/IagoNovoaAntunes2001/garage-flow/pull/51
