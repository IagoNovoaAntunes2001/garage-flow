# -*- coding: utf-8 -*-
"""Gera docs/submission/phase-3-submission.pdf (entrega da fase 3)."""
from fpdf import FPDF

VIDEO = "https://youtu.be/ekeHmbFtw4g"
REPOS = [
    ("garage-flow", "Aplicação (Kotlin/Spring), manifests Kubernetes, docs e Spec Kit",
     "https://github.com/IagoNovoaAntunes2001/garage-flow"),
    ("garage-flow-auth-lambda", "Lambdas de autenticação de cliente, JWT authorizer e notificações + Terraform",
     "https://github.com/IagoNovoaAntunes2001/garage-flow-auth-lambda"),
    ("garage-flow-infra-database", "Terraform do RDS PostgreSQL compartilhado",
     "https://github.com/IagoNovoaAntunes2001/garage-flow-infra-database"),
    ("garage-flow-infra-kubernetes", "Terraform de VPC/EKS, IAM bootstrap e runner de deploy na VPC",
     "https://github.com/IagoNovoaAntunes2001/garage-flow-infra-kubernetes"),
]
DOCS = [
    ("Diagrama de componentes (nuvem, APIs, banco, monitoramento)", "https://github.com/IagoNovoaAntunes2001/garage-flow/blob/main/docs/architecture/phase-3-components.md"),
    ("Diagramas de sequência (autenticação CPF e abertura de OS)", "https://github.com/IagoNovoaAntunes2001/garage-flow/blob/main/docs/architecture/phase-3-sequences.md"),
    ("Modelo ER, justificativa do banco e relacionamentos", "https://github.com/IagoNovoaAntunes2001/garage-flow/blob/main/docs/database/er-diagram.md"),
    ("RFCs e ADRs (decisões técnicas)", "https://github.com/IagoNovoaAntunes2001/garage-flow/tree/main/docs/architecture"),
    ("OpenAPI + coleção Postman das APIs", "https://github.com/IagoNovoaAntunes2001/garage-flow/tree/main/docs/api"),
    ("CI/CD corporativo (pipeline, environments, OIDC)", "https://github.com/IagoNovoaAntunes2001/garage-flow/blob/main/docs/operations/cicd.md"),
    ("Validação final da fase 3 (evidências)", "https://github.com/IagoNovoaAntunes2001/garage-flow/blob/main/docs/operations/phase-3-final-validation.md"),
    ("Retrospectiva de custos AWS/Datadog", "https://github.com/IagoNovoaAntunes2001/garage-flow/blob/main/docs/operations/phase-3-cost-retrospective.md"),
    ("Backup/restore do RDS (ensaio)", "https://github.com/IagoNovoaAntunes2001/garage-flow-infra-database/blob/main/docs/backup-restore.md"),
]
RUNTIME = [
    ("API de homologação (API Gateway -> NLB -> EKS)", "https://r59jwsdf38.execute-api.us-east-2.amazonaws.com"),
    ("Dashboard Datadog - Operação", "https://app.datadoghq.com/dashboard/4i5-cy6-etf/garage-flow--operao"),
    ("Dashboard Datadog - Ordens de serviço", "https://app.datadoghq.com/dashboard/ixm-ed8-7th/garage-flow--ordens-de-servio"),
]
EVIDENCIAS = [
    "CI/CD: build+testes em PR, plan Terraform sem destroy, apply automático em homologação nos 3 repos de infra, deploy da aplicacao via runner CodeBuild dentro da VPC.",
    "Protecao de branches: push direto rejeitado em develop/main; checks build e branch-policy obrigatórios.",
    "Seguranca do gateway: rotas ADMIN/CUSTOMER retornam 401 sem token; rate limit do login devolve 429 sob rajada; actuator nao exposto.",
    "Observabilidade: 2 dashboards e 9 monitores no Datadog; logs JSON com correlation-id propagado para traces.",
    "Banco: ensaio de restore do RDS validado (snapshot restaurado em instância temporária, depois removida).",
    "Notificações: fluxo SQS -> Lambda -> SES validado em homologação, com DLQ e idempotencia.",
]

pdf = FPDF(orientation="P", unit="mm", format="A4")
pdf.set_auto_page_break(auto=True, margin=18)
pdf.add_page()

def mc(txt, size=10, style="", color=None, indent="", link=None, h=5.2):
    pdf.set_x(pdf.l_margin)
    pdf.set_font("helvetica", style, size)
    if color: pdf.set_text_color(*color)
    pdf.multi_cell(0, h, indent + txt, link=link, new_x="LMARGIN", new_y="NEXT")
    pdf.set_text_color(0, 0, 0)

def h2(t):
    pdf.ln(3)
    mc(t, size=12.5, style="B", color=(20, 60, 120), h=7)

mc("Garage Flow - Fase 3 - Entrega do Tech Challenge", size=16, style="B", h=8)
mc("13SOAT - Sistema de gestão de oficina mecânica. Data: 2026-12-09.", size=10)

h2("1. Video de demonstração (até 15 min)")
mc("Demonstração de autenticação por CPF, pipeline CI/CD, deploy, APIs protegidas, dashboards, logs e traces:")
mc(VIDEO, size=10, color=(0, 0, 200), indent="  ", link=VIDEO)

h2("2. Repositórios (todos públicos)")
for name, desc, url in REPOS:
    mc("- " + name + " - " + desc, indent="  ")
    mc(url, size=9.5, color=(0, 0, 200), indent="      ", link=url)

h2("3. Confirmação de acesso do usuário soat-architecture")
mc("Conforme exigido pelo enunciado, o usuário soat-architecture foi adicionado como colaborador em TODOS os repositórios, com permissão de escrita (write), verificado via API do GitHub em 2026-12-09:")
for name, _, _ in REPOS:
    mc("- " + name + ": soat-architecture = write (colaborador confirmado)", indent="  ")

h2("4. Documentação")
for label, url in DOCS:
    mc("- " + label, indent="  ")
    mc(url, size=9.5, color=(0, 0, 200), indent="      ", link=url)

h2("5. Deploys ativos e observabilidade")
mc("Estrategia de ambientes: branch develop = homologação (deploy automático via pipeline); branch main = produção (deploy automático com aprovação humana no environment 'produção'). EKS e RDS físicos compartilhados com isolamento lógico por namespace/database (ADR-008). Producao nao possui exposição publica por decisao de custo/segurança.")
for label, url in RUNTIME:
    mc("- " + label, indent="  ")
    mc(url, size=9.5, color=(0, 0, 200), indent="      ", link=url)

h2("6. Resumo das evidências")
for b in EVIDENCIAS:
    mc("- " + b, indent="  ")

pdf.output("docs/submission/phase-3-submission.pdf")
print("PDF gerado em docs/submission/phase-3-submission.pdf")
