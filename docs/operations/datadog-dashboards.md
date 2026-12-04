# Dashboards Datadog — aplicação e exportação controladas

**Status em 2026-12-04:** os dashboards `Garage Flow — Operação` (`4i5-cy6-etf`) e `Garage Flow — Ordens de serviço` (`ixm-ed8-7th`) estão aplicados e reconciliados. O painel de OS teve as duas queries de duração corrigidas remotamente para tags de status minúsculas e T033 foi concluída. Nenhuma chave, e-mail, webhook ou token está gravado neste repositório.

## Artefatos versionados

| Arquivo | Recurso | Observação |
| --- | --- | --- |
| `observability/datadog/dashboard-operacao.json` | `Garage Flow — Operação` | tráfego, erros, latência, pods, CPU/memória versus request/limit, HPA, restarts e lacuna AWS |
| `observability/datadog/dashboard-ordens-servico.json` | `Garage Flow — Ordens de serviço` | volume diário de OS, transições, duração por status, decisões, notificações e integrações |
| `observability/datadog/monitors.json` | monitores obrigatórios | ver T038; não faz parte do procedimento de dashboards |

Os JSONs são corpos de `POST /api/v1/dashboard`. Eles usam template variables `env`, `service` e `version`. O default operacional é `env=homologacao`, `service=garage-flow`, `version=*`; a demonstração deve escolher a versão implantada quando disponível.

## Premissas das consultas

1. Métricas customizadas seguem o namespace OpenMetrics `garage_flow` e os nomes curtos documentados em `observability/datadog/README.md`.
2. Counters Prometheus aparecem no Datadog com sufixo `.count` — por exemplo, `garage_flow.service_orders.count`.
3. Histogramas Prometheus são enviados como distribuições. Por isso consultas HTTP usam `count:garage_flow.http_server_requests_seconds` e `p95:garage_flow.http_server_requests_seconds`, não uma métrica `.count` adicional de histograma.
4. Percentis são aproximações limitadas pelos buckets configurados na aplicação. A precisão é suficiente para operação/demonstração, não para SLO formal.
5. Métricas de RDS/API Gateway/Lambda dependem da integração AWS-Datadog, atualmente manual e fora do MVP Terraform. Seus widgets foram mantidos para tornar a lacuna visível.
6. As consultas foram executadas na organização autorizada. Valores de tags de status de OS chegam em minúsculas no Datadog (por exemplo, `status:in_diagnosis`), embora os enums da aplicação sejam maiúsculos; filtrar pelos valores observados, não pelos nomes do domínio.
7. “Percentile aggregations” estão ativadas nas distribuições `garage_flow.http_server_requests_seconds` e `garage_flow.service_order_status_duration_seconds`. Ambas exibiram p50/p95 após tráfego controlado novo em 2026-12-04. Os pontos anteriores à ativação não devem ser usados para concluir que os percentis estão indisponíveis.
8. As labels `tags.datadoghq.com/env|service|version` ficam no metadata do Deployment, no template do pod e no HPA. O pipeline/manual de deploy substitui o placeholder `dev` pela tag real da imagem nos três lugares para que métricas Kubernetes State do workload/HPA carreguem as unified tags.

## Validação local obrigatória antes de aplicar

Estas verificações não acessam a conta Datadog:

```sh
python3 -m json.tool observability/datadog/dashboard-operacao.json >/dev/null
python3 -m json.tool observability/datadog/dashboard-ordens-servico.json >/dev/null
python3 - <<'PY'
import json
from pathlib import Path
for file in ['observability/datadog/dashboard-operacao.json', 'observability/datadog/dashboard-ordens-servico.json']:
    payload = json.loads(Path(file).read_text())
    assert payload['title'].startswith('Garage Flow —')
    assert payload['layout_type'] == 'ordered'
    assert 'env' in {item['name'] for item in payload['template_variables']}
    text = json.dumps(payload)
    if payload['title'] == 'Garage Flow — Operação':
        assert 'kubernetes.cpu.limits' in text
        assert 'kubernetes.memory.limits' in text
        assert 'kubernetes_state.hpa.current_replicas' in text
        assert 'kubernetes_state.hpa.desired_replicas' in text
        assert 'kubernetes_state.hpa.min_replicas' in text
        assert 'kubernetes_state.hpa.max_replicas' in text
    for forbidden in ['DD_API_KEY', 'DD_APP_KEY', 'authorization:', 'Bearer ', 'x-correlation-id:', 'correlationId']:
        assert forbidden not in text, forbidden
print('dashboards locais aprovados')
PY
```

## Aplicação e reconciliação autorizadas

Executar somente depois que o responsável autorizar explicitamente a conta/organização, o recurso e o ambiente. Antes de reconciliar `ixm-ed8-7th`, comparar a versão remota com o JSON versionado e limitar o PUT ao dashboard Garage Flow de OS; o script abaixo percorre **ambos** os dashboards e não deve ser usado sem essa revisão. Usar credenciais fornecidas por variáveis de ambiente ou gerenciador de segredos; nunca gravar valores no shell history compartilhado, arquivos ou saída de logs.

Pré-requisitos:

```sh
export DD_SITE=datadoghq.com
export DD_API_KEY='<fornecido externamente>'
export DD_APP_KEY='<fornecido externamente>'
```

Criar ou atualizar pelo título, sem imprimir segredos:

```sh
python3 - <<'PY'
import json
import os
import urllib.request
import urllib.error
from pathlib import Path

site = os.environ.get('DD_SITE', 'datadoghq.com')
api_key = os.environ['DD_API_KEY']
app_key = os.environ['DD_APP_KEY']
base = f'https://api.{site}/api/v1/dashboard'
headers = {
    'Content-Type': 'application/json',
    'DD-API-KEY': api_key,
    'DD-APPLICATION-KEY': app_key,
}

def request(method, url, body=None):
    data = None if body is None else json.dumps(body).encode()
    req = urllib.request.Request(url, data=data, method=method, headers=headers)
    with urllib.request.urlopen(req, timeout=30) as response:
        return json.loads(response.read() or b'{}')

for file in [
    'observability/datadog/dashboard-operacao.json',
    'observability/datadog/dashboard-ordens-servico.json',
]:
    payload = json.loads(Path(file).read_text())
    existing = request('GET', base).get('dashboards', [])
    match = next((item for item in existing if item.get('title') == payload['title']), None)
    if match:
        result = request('PUT', f"{base}/{match['id']}", payload)
        action = 'updated'
    else:
        result = request('POST', base, payload)
        action = 'created'
    print(f"{action} title={result.get('title')} id={result.get('id')}")
PY
```

O ID retornado pode ser copiado para evidências não sensíveis em `docs/operations/observability-validation.md` ou `docs/submission/`. Não editar o JSON para depender de IDs antes da primeira aplicação.

## Exportação e reconciliação de drift

Depois de alterações autorizadas na UI, exportar somente para comparação ou backup temporário:

```sh
curl -sS \
  -H "DD-API-KEY: ${DD_API_KEY}" \
  -H "DD-APPLICATION-KEY: ${DD_APP_KEY}" \
  "https://api.${DD_SITE}/api/v1/dashboard/<dashboard_id>" \
  -o /tmp/dashboard-export.json
```

Antes de devolver alterações ao repositório:

1. remover campos somente de leitura (`id`, `url`, `created_at`, `modified_at`, `author_handle`, `author_name` e metadados equivalentes);
2. revisar se nenhuma consulta passou a usar ID de OS, correlation ID, documento, e-mail, usuário, IP ou wildcard irrestrito;
3. revisar se nenhum texto contém endereço de e-mail, webhook, token ou canal sensível;
4. validar o JSON localmente;
5. registrar o motivo da mudança no PR e atualizar este procedimento se o fluxo mudar.

A fonte de verdade desejada é o arquivo versionado. Edição manual na UI sem reconciliação é drift e deve ser corrigida ou documentada como pendência.

## Desativação/remoção

Excluir dashboard é ação externa e potencialmente destrutiva para evidências. Somente executar com autorização explícita, após confirmar que o dashboard pertence ao Garage Flow e não ao DossiVerde. Preferir arquivar/preservar exportação não sensível antes da remoção. Nunca usar exclusão em massa por prefixo sem revisão visual dos títulos.


## Compatibilidade observada na API em 2026-12-04

A API atual rejeitou três partes da primeira definição estática: `is_read_only` foi descontinuado, tags arbitrárias no metadata do dashboard são restritas, e `live_span` não é aceito nos widgets timeseries. As definições versionadas foram ajustadas. A segregação dos dashboards é feita pelo prefixo `Garage Flow —` e pelas tags `service/env/version/project` dentro das consultas, não pelo campo `tags` do metadata do dashboard.

Em `2026-12-04T16:03Z`, a query de duração média/p95 do dashboard de OS retornou 0 séries para `status IN (IN_DIAGNOSIS,IN_EXECUTION,FINISHED)`, apesar de haver pontos recentes com `status:in_diagnosis`. As consultas com valores em minúsculas retornaram dados, e o JSON local foi corrigido. Em reconciliação autorizada posterior, o recurso remoto `ixm-ed8-7th` também foi corrigido e revalidado; o widget de duração não deve mais ser tratado como pendente por causa desse filtro.
