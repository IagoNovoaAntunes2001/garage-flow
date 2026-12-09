#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 ]]; then
  echo "Usage: GARAGE_FLOW_IMAGE=<image-ref> GARAGE_FLOW_IMAGE_TAG=<tag> GARAGE_FLOW_DATABASE_HOST=<host> $0 <output-dir>" >&2
  exit 2
fi

: "${GARAGE_FLOW_IMAGE:?set GARAGE_FLOW_IMAGE to the immutable ECR image reference}"
: "${GARAGE_FLOW_IMAGE_TAG:?set GARAGE_FLOW_IMAGE_TAG to the deployed image tag/version}"
: "${GARAGE_FLOW_DATABASE_HOST:?set GARAGE_FLOW_DATABASE_HOST to the private RDS endpoint hostname}"

output_dir="$1"
repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd -P)"

output_dir="$(python3 -c 'import os, sys; print(os.path.realpath(sys.argv[1]))' "$output_dir")"
case "$output_dir" in
  "$repo_root"|"$repo_root"/*)
    echo "Refusing to render inside the repository; choose a temporary output directory such as /tmp/garage-flow-k8s-rendered." >&2
    exit 2
    ;;
esac
mkdir -p "$output_dir"

python3 - "$repo_root/k8s" "$output_dir" <<'PY'
import os
import sys
from pathlib import Path

source_dir = Path(sys.argv[1])
output_dir = Path(sys.argv[2])
replacements = {
    "placeholder.invalid/garage-flow:replace-me": os.environ["GARAGE_FLOW_IMAGE"],
    "replace-with-image-tag": os.environ["GARAGE_FLOW_IMAGE_TAG"],
    "replace-with-rds-host.invalid": os.environ["GARAGE_FLOW_DATABASE_HOST"],
}
if os.environ.get("GARAGE_FLOW_NOTIFICATION_QUEUE_URL"):
    replacements["replace-with-notification-queue-url"] = os.environ["GARAGE_FLOW_NOTIFICATION_QUEUE_URL"]
for name, value in replacements.items():
    if "\n" in value or "\r" in value:
        raise SystemExit(f"Replacement for {name} must not contain line breaks")

rendered = 0
for source in sorted(source_dir.glob("*.yaml")):
    text = source.read_text()
    for placeholder, value in replacements.items():
        text = text.replace(placeholder, value)
    target = output_dir / source.name
    target.write_text(text)
    rendered += 1

print(f"Rendered {rendered} Kubernetes manifests to {output_dir}")
print("Review the rendered files before applying them; this script does not access AWS or Kubernetes.")
PY
