# Auditoria de segredos antes da separação de repositórios

**Data**: 2026-12-03
**Escopo**: arquivos que serão copiados/movidos para `garage-flow-auth-lambda`, `garage-flow-infra-kubernetes` e `garage-flow-infra-database`, conforme `specs/004-fase-3-corporativa/repo-inventory.md`.
**Método**: varredura automatizada por padrões de segredo, dados pessoais, identificadores de conta e arquivos locais, seguida de revisão manual dos pontos de atenção. Nenhum arquivo foi alterado.

## Resultado executivo

**Aprovado para cópia com ressalvas documentadas.** Não foram encontrados segredos reais, chaves privadas, tokens JWT, credenciais AWS, dados pessoais identificáveis (CPF/CNPJ/e-mail) ou arquivos de variáveis locais nos artefatos a migrar. As ressalvas abaixo precisam acompanhar a migração.

## Varreduras executadas

| Verificação | Comando/padrão | Resultado |
| --- | --- | --- |
| Chaves privadas | `BEGIN .* PRIVATE KEY` | nada em `infra/`, `k8s/`, `.github/` |
| AWS access keys | `AKIA[0-9A-Z]{16}` | nada encontrado |
| Tokens GitHub | `ghp_*`, `github_pat_*`, `xox*` | nada encontrado |
| JWTs reais | `eyJ*.*.*` em `infra/`, `k8s/`, `.github/`, `docs/`, `specs/`, `src/` | nada encontrado |
| CPF/CNPJ formatados | `\d{3}\.\d{3}\.\d{3}-\d{2}` | nada em `infra/`, `k8s/`, `docs/`, `specs/` |
| E-mails | regex de e-mail | nenhum endereço real em `infra/`, `k8s/`, `.github/`, `docs/`, `specs/` (apenas placeholders como `no-reply@example.com` em configuração da aplicação, que não migra) |
| ARNs/account IDs hardcoded | `arn:aws*`, `\b[0-9]{12}\b` em `infra/*.tf` | nenhum — tudo parametrizado por variáveis/data sources |
| Strings de alta entropia | `[A-Za-z0-9/+]{40,}` em `infra/*.tf` | nada além de referências de políticas |
| Arquivos locais de variáveis/segredos | `*.tfvars`, `.env`, `*.pem`, `*.key` | nenhum no working tree |
| State/plano Terraform local | `*.tfstate`, `*.tfplan`, `.terraform/` | ausentes do working tree e cobertos por `.gitignore` |

## Pontos de atenção por destino

### `garage-flow-auth-lambda`

1. **`infra/authorizer/test_handler.py`** contém a constante de teste `SECRET = "0123456789abcdef0123456789abcdef"`. É um valor sintético de teste, não credencial real — aceitável, mas deve permanecer documentado como fixture de teste e nunca ser reutilizado como segredo real.
2. `handler.py` lê `JWT_SECRET_ARN` de variável de ambiente e busca o valor no Secrets Manager em runtime — desenho correto, sem segredo no código. Manter esse padrão na evolução para authorizer CUSTOMER e na function de autenticação CPF.
3. A nova function de autenticação CPF precisará de credencial de banco read-only: provisionar via Secrets Manager e nunca como variável de ambiente em plaintext no Terraform ou no repositório (ver T018/T021 da spec 004 e threat model T008).

### `garage-flow-infra-kubernetes`

1. `infra/gateway.tf` referencia `var.jwt_secret_arn` — ARN não é segredo, mas o valor do segredo JWT bruto **existe fora do Terraform** (criado manualmente). Na migração, documentar que o segredo continua fora do state e do repositório.
2. `k8s/karpenter/*` e `infra/karpenter.tf` não contêm segredos; somente nomes de cluster/roles parametrizados.
3. Nenhum kubeconfig foi encontrado no repositório; `.gitignore` cobre `kubeconfig*` e `.kube/`. Reforçar essa exclusão no novo repositório.

### `garage-flow-infra-database`

1. `infra/application-secrets.tf` usa `data "aws_secretsmanager_secret"` — referência por nome/ARN, sem valores. O conteúdo dos segredos `garage-flow/database-app`, `garage-flow/jwt`, `garage-flow/bootstrap-admin`, `garage-flow/integration` **não** está no repositório nem deve ser copiado.
2. A senha mestra do RDS é gerenciada pelo próprio RDS (`manage_master_user_password=true`); o estado contém apenas o ARN do segredo gerado, não o valor.
3. `infra/scripts/check_database_plan.py` e seu teste não contêm segredos — somente regras de guardrail.

### O que permanece em `garage-flow` (fora do escopo desta auditoria, mas registrado)

- `.env.example` e `docker-compose.yml` contêm credenciais **placeholder de desenvolvimento local** (`change-me-*`). São valores descartáveis e documentados como tais; não são usados em ambientes reais. Manter essa convenção explícita no README.
- `src/test/resources/application-test.properties` usa segredo JWT sintético de teste — aceitável como fixture, mesmo padrão do authorizer.

## Riscos residuais e recomendações

1. **Terraform state remoto contém dados sensíveis** (ex.: ARNs, atributos de recursos e potencialmente valores marcados como sensitive). Ele **não** faz parte dos repositórios novos; o backup exigido pela T004 fica fora de qualquer repositório, em `~/.garage-flow-state-backups/`.
2. Ao copiar arquivos para os novos repositórios, repetir esta auditoria no destino **antes do primeiro push público** — os repos serão públicos como o atual.
3. Recomenda-se adicionar scanning de segredos em CI nos quatro repositórios (ex.: gitleaks ou trufflehog) como check obrigatório; registrar essa decisão nos RFCs da fase 3 (T061).
4. Histórico git do monorepo **não** será migrado (decisão D3: repos novos limpos), o que elimina o risco de arrastar segredos históricos. Se essa decisão mudar, uma auditoria de histórico (`git log -p`/gitleaks) passa a ser obrigatória antes da migração.
5. `.gitignore` atual já cobre `.env*`, `*.tfvars`, `*.tfstate*`, `kubeconfig*`, `*.secret.yaml` — replicar no primeiro commit de cada novo repositório.

## Aprovação

Auditoria executada e registrada em 2026-12-03 sem achados bloqueantes. A cópia dos artefatos está liberada do ponto de vista de segredos, condicionada às ressalvas acima e à confirmação explícita do responsável para a criação dos repositórios (T009).
