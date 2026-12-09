#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."

python3 - <<'PY'
import json
import re
import sys
from pathlib import Path

failures = []
checks = 0


def check(condition, message):
    global checks
    checks += 1
    if not condition:
        failures.append(message)


def read_required(path):
    content = Path(path).read_text() if Path(path).is_file() else ""
    check(bool(content), f"arquivo obrigatório ausente ou vazio: {path}")
    return content


def scalar_value(text, key):
    lines = text.splitlines()
    for index, line in enumerate(lines):
        stripped = line.strip()
        if not stripped.startswith(f"{key}:"):
            continue
        indent = len(line) - len(line.lstrip())
        raw = stripped.split(":", 1)[1].strip()
        if raw not in {"|", "|-", "|+", ">", ">-", ">+"}:
            return raw.strip("'\"")
        block = []
        for following in lines[index + 1:]:
            if following.strip():
                following_indent = len(following) - len(following.lstrip())
                if following_indent <= indent:
                    break
                block.append(following[indent + 2:])
            else:
                block.append("")
        return "\n".join(block).strip()
    return ""


def env_value(text, name):
    match = re.search(
        rf"-\s+name:\s*{re.escape(name)}\s*\n\s*value:\s*\"?([^\"\n]+)\"?",
        text,
    )
    return match.group(1).strip() if match else ""


deployment = read_required("k8s/deployment.yaml")
service = read_required("k8s/service.yaml")
hpa = read_required("k8s/hpa.yaml")
values = read_required("k8s/datadog/values.yaml")
secret_example = read_required("k8s/datadog/secret.example.yaml")

check(not re.search(r"(?i)\blatest\b", deployment), "k8s/deployment.yaml não pode conter 'latest'")
check(not re.search(r"(?i)\blatest\b", values), "k8s/datadog/values.yaml não pode conter 'latest'")

for key, expected in {
    "tags.datadoghq.com/env": "homologacao",
    "tags.datadoghq.com/service": "garage-flow",
    "tags.datadoghq.com/version": "replace-with-image-tag",
}.items():
    pattern = rf"^\s*{re.escape(key)}:\s*\"?{re.escape(expected)}\"?\s*$"
    check(re.search(pattern, deployment, re.MULTILINE), f"label unificada ausente ou incorreta: {key}")

for object_name, manifest in {
    "Deployment": deployment,
    "HPA": hpa,
}.items():
    object_header = manifest.split("\nspec:", 1)[0]
    check("  labels:" in object_header, f"{object_name} deve declarar labels no metadata do objeto")
    for key, expected in {
        "tags.datadoghq.com/env": "homologacao",
        "tags.datadoghq.com/service": "garage-flow",
        "tags.datadoghq.com/version": "replace-with-image-tag",
    }.items():
        pattern = rf"^\s*{re.escape(key)}:\s*\"?{re.escape(expected)}\"?\s*$"
        check(re.search(pattern, object_header, re.MULTILINE),
              f"label unificada ausente ou incorreta no metadata do {object_name}: {key}")

check(re.search(r"^\s*admission\.datadoghq\.com/enabled:\s*\"true\"", deployment, re.MULTILINE) is not None,
      "label admission.datadoghq.com/enabled=true ausente")
check(re.search(r"^\s*admission\.datadoghq\.com/java-lib\.version:\s*\"v1\.69\.1\"", deployment, re.MULTILINE) is not None,
      "versão fixa do tracer Java deve ser v1.69.1")

checks_raw = scalar_value(deployment, "ad.datadoghq.com/backend.checks")
openmetrics = {}
try:
    openmetrics = json.loads(checks_raw).get("openmetrics", {})
except json.JSONDecodeError:
    pass
check(bool(openmetrics), "anotação ad.datadoghq.com/backend.checks deve ser JSON válido com openmetrics")
instances = openmetrics.get("instances", [])
instance = instances[0] if instances else {}
expected_metrics = [
    {"garage_flow_service_orders": "service_orders"},
    {"garage_flow_service_order_status_transitions": "service_order_status_transitions"},
    {"garage_flow_service_order_status_duration_seconds": "service_order_status_duration_seconds"},
    {"garage_flow_service_order_external_decisions": "service_order_external_decisions"},
    {"garage_flow_status_notifications_sent": "status_notifications_sent"},
    {"garage_flow_status_notifications_failed": "status_notifications_failed"},
    {"garage_flow_integration_errors": "integration_errors"},
    "http_server_requests_seconds",
    "jvm_memory_used_bytes",
    "jvm_threads_live_threads",
    "process_cpu_usage",
    "process_uptime_seconds",
]
metric_sources = [
    next(iter(metric)) if isinstance(metric, dict) else metric
    for metric in instance.get("metrics", [])
]
check(instance.get("openmetrics_endpoint") == "http://%%host%%:8081/actuator/prometheus",
      "OpenMetrics deve raspar somente a porta interna 8081 e /actuator/prometheus")
check(instance.get("namespace") == "garage_flow", "namespace OpenMetrics deve ser garage_flow")
check(instance.get("metrics") == expected_metrics,
      "lista de métricas OpenMetrics diverge da lista aprovada de cardinalidade controlada")
check(all(not source.endswith("_total") for source in metric_sources),
      "counters OpenMetrics devem ser declarados sem o sufixo reservado _total")
check(all(source not in {".*", ".+"} and not source.startswith(".*") for source in metric_sources),
      "métricas OpenMetrics não podem usar wildcard irrestrito")
check(instance.get("max_returned_metrics") == 2000, "max_returned_metrics deve permanecer limitado a 2000")
check(instance.get("histogram_buckets_as_distributions") is True,
      "histogramas HTTP/duração devem ser enviados como distribuições")

logs_raw = scalar_value(deployment, "ad.datadoghq.com/backend.logs")
logs_config = []
try:
    logs_config = json.loads(logs_raw)
except json.JSONDecodeError:
    pass
check(isinstance(logs_config, list) and len(logs_config) == 1,
      "anotação de logs deve conter exatamente uma configuração")
log_entry = logs_config[0] if isinstance(logs_config, list) and logs_config else {}
check(log_entry.get("source") == "java" and log_entry.get("service") == "garage-flow",
      "logs do backend devem usar source=java e service=garage-flow")
check(log_entry.get("tags") == ["project:garage-flow"],
      "tags explícitas de logs devem se limitar a project:garage-flow")

for name, expected in {
    "APP_ENV": "homologacao",
    "APP_VERSION": "replace-with-image-tag",
    "DD_LOGS_INJECTION": "true",
    "DD_TRACE_REQUEST_HEADER_TAGS": "x-correlation-id:correlation_id",
    "DD_TRACE_RESPONSE_HEADER_TAGS": "x-correlation-id:correlation_id",
}.items():
    check(env_value(deployment, name) == expected, f"variável {name} ausente ou incorreta")

check(not re.search(r"orderId|notificationId|correlationId|\bcpf\b|\bcnpj\b|documento|e-mail|email", deployment, re.IGNORECASE),
      "manifest não pode introduzir identificadores sensíveis como labels/tags")

check(re.search(r"-\s+name:\s+http\s*\n\s+containerPort:\s+8080", deployment) is not None,
      "container backend deve expor http em 8080")
check(re.search(r"-\s+name:\s+management\s*\n\s+containerPort:\s+8081", deployment) is not None,
      "container backend deve expor management em 8081")
for probe in ("startupProbe", "livenessProbe", "readinessProbe"):
    probe_match = re.search(rf"{probe}:\s*\n\s+httpGet:\s*\n\s+path:\s*([^\n]+)\s*\n\s+port:\s*management", deployment)
    check(probe_match is not None, f"{probe} deve usar a porta nomeada management")
check(deployment.count("path: /actuator/health/liveness") >= 2,
      "startup/liveness devem usar /actuator/health/liveness")
check("path: /actuator/health/readiness" in deployment,
      "readiness deve usar /actuator/health/readiness")

check(re.search(r"-\s+name:\s+http\s*\n\s+port:\s+80\s*\n\s+targetPort:\s+http\s*\n\s+nodePort:\s+30080", service) is not None,
      "Service deve manter HTTP 80 -> http/30080")
check(re.search(r"-\s+name:\s+management\s*\n\s+port:\s+8081\s*\n\s+targetPort:\s+management\s*\n\s+nodePort:\s+30081", service) is not None,
      "Service deve expor management 8081 -> management/30081 somente para uso interno")

for snippet, message in [
    ("  site: datadoghq.com", "site Datadog deve ser datadoghq.com"),
    ("  clusterName: garage-flow-shared", "clusterName deve distinguir o EKS real garage-flow-shared"),
    ("    - \"project:garage-flow\"", "Agent deve carregar tag project:garage-flow"),
    ("    - \"env:homologacao\"", "configuração base do Agent deve ser explicitamente de homologacao"),
    ("  apiKeyExistingSecret: datadog-credentials", "Agent deve usar somente secret externo datadog-credentials"),
    ("  kubeStateMetricsEnabled: false", "kube-state-metrics legado deve permanecer desativado"),
    ("    collectSecretMetrics: false", "coleta de métricas de Secret deve permanecer desativada"),
    ("    labelsAsTags:\n      deployment:\n        tags_datadoghq_com_env: env\n        tags_datadoghq_com_service: service\n        tags_datadoghq_com_version: version\n      horizontalpodautoscaler:\n        tags_datadoghq_com_env: env\n        tags_datadoghq_com_service: service\n        tags_datadoghq_com_version: version", "Kubernetes State Core deve mapear unified tags controladas de Deployment/HPA"),
    ("  collectEvents: true", "coleta mínima de eventos Kubernetes deve estar ativa"),
    ("  logs:\n    enabled: true\n    containerCollectAll: false", "logs devem estar ativos sem coletar todos os containers indiscriminadamente"),
    ("  apm:\n    socketEnabled: true\n    portEnabled: false", "APM deve usar socket Unix sem hostPort TCP"),
    ("  processAgent:\n    enabled: false", "process agent deve permanecer desativado na coleta mínima"),
    ("  orchestratorExplorer:\n    enabled: false", "orchestrator explorer deve permanecer desativado na coleta mínima"),
    ("  containerImageCollection:\n    enabled: false", "coleta de metadados de imagens deve permanecer desativada na coleta mínima"),
    ("  containerLifecycle:\n    enabled: false", "eventos de ciclo de vida de containers devem permanecer desativados na coleta mínima"),
    ("  remoteConfiguration:\n    enabled: false", "remote configuration legada deve permanecer desativada na validação controlada"),
    ("  operator:\n    enabled: false", "Datadog Operator deve permanecer desativado na instalação mínima"),
    ("    enabled: true\n    mutateUnlabelled: false\n    configMode: service\n    failurePolicy: Ignore", "Admission Controller deve ser opt-in, usar configMode service compatível com PodSecurity e failurePolicy Ignore"),
]:
    check(snippet in values, message)
check(re.search(r"^remoteConfiguration:\n  enabled: false\s*$", values, re.MULTILINE) is not None,
      "remoteConfiguration preferencial de nível superior deve permanecer desativada")

network_policy = read_required("k8s/network-policy.yaml")
for snippet, message in [
    ("name: allow-datadog-apm-egress", "NetworkPolicy deve conter egresso APM dedicado ao Datadog"),
    ("kubernetes.io/metadata.name: datadog", "egresso APM deve restringir namespace destino a datadog"),
    ("app: datadog-agent", "egresso APM deve restringir pods destino ao Datadog Agent"),
    ("172.20.0.0/16", "egresso APM deve incluir apenas o CIDR de Services necessário"),
    ("port: 8126", "egresso APM deve ficar limitado à porta TCP 8126"),
]:
    check(snippet in network_policy, message)
for snippet, message in [
    ("memory: 192Mi", "resources controlados devem existir para agentes Datadog"),
    ("memory: 96Mi", "resources controlados devem existir para o Cluster Agent"),
]:
    check(snippet in values, message)
check(not re.search(r"^\s*apiKey:\s*\S+", values, re.MULTILINE), "values.yaml não pode conter apiKey literal")
check(not re.search(r"^\s*appKey:\s*\S+", values, re.MULTILINE), "values.yaml não pode conter appKey literal")

check("api-key: \"<DATADOG_API_KEY>\"" in secret_example,
      "secret.example.yaml deve documentar somente o placeholder da chave api-key")
check(not re.search(r"\b[a-fA-F0-9]{32,64}\b", secret_example),
      "secret.example.yaml não pode conter sequência com formato de chave real")

if failures:
    print("Validação de observabilidade Kubernetes FALHOU:")
    for failure in failures:
        print(f"- {failure}")
    sys.exit(1)

print(f"Validação de observabilidade Kubernetes aprovada ({checks} verificações).")
PY
