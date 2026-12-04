#!/usr/bin/env bash
# Backup externo do Terraform state remoto do Garage Flow.
#
# Uso:
#   AWS_PROFILE=garage-flow infra/scripts/backup_terraform_state.sh
#
# O backup é gravado fora do repositório, em ~/.garage-flow-state-backups/,
# com permissão restrita. O state contém dados sensíveis: nunca copie os
# arquivos gerados para dentro do repositório nem os envie a terceiros.
set -euo pipefail

PROFILE="${AWS_PROFILE:-garage-flow}"
BUCKET="${TF_STATE_BUCKET:-garage-flow-tfstate-361659539017-us-east-2}"
KEY="${TF_STATE_KEY:-garage-flow/terraform.tfstate}"
REGION="${AWS_REGION:-us-east-2}"
DEST_DIR="${STATE_BACKUP_DIR:-$HOME/.garage-flow-state-backups}"
TIMESTAMP="$(date -u +%Y%m%dT%H%M%SZ)"
DEST="$DEST_DIR/$TIMESTAMP"

mkdir -p "$DEST"
chmod 700 "$DEST_DIR" "$DEST"

echo "==> Verificando identidade AWS (perfil: $PROFILE)"
aws sts get-caller-identity --profile "$PROFILE" --output json > "$DEST/caller-identity.json"
account=$(python3 -c "import json;print(json.load(open('$DEST/caller-identity.json'))['Account'])")
if [ "$account" != "361659539017" ]; then
  echo "Conta inesperada: $account (esperada 361659539017). Abortando." >&2
  exit 1
fi

echo "==> Baixando state atual de s3://$BUCKET/$KEY"
aws s3api get-object --profile "$PROFILE" --region "$REGION" \
  --bucket "$BUCKET" --key "$KEY" "$DEST/terraform.tfstate" > "$DEST/get-object-metadata.json"

echo "==> Registrando manifesto de versões do objeto (backup versionado)"
aws s3api list-object-versions --profile "$PROFILE" --region "$REGION" \
  --bucket "$BUCKET" --prefix "$KEY" --output json > "$DEST/object-versions.json" || \
  echo '{"warning":"list-object-versions indisponivel"}' > "$DEST/object-versions.json"

echo "==> Calculando integridade"
if command -v shasum >/dev/null 2>&1; then
  (cd "$DEST" && shasum -a 256 terraform.tfstate > SHA256SUMS)
else
  (cd "$DEST" && sha256sum terraform.tfstate > SHA256SUMS)
fi

chmod 600 "$DEST"/terraform.tfstate "$DEST"/*.json "$DEST"/SHA256SUMS 2>/dev/null || true

bytes=$(wc -c < "$DEST/terraform.tfstate" | tr -d ' ')
echo "==> Backup concluído em $DEST ($bytes bytes)"
echo "    NÃO copie este diretório para o repositório. Registrar somente o caminho e o checksum."
cat "$DEST/SHA256SUMS"
