#!/usr/bin/env bash
set -euo pipefail
report=$("$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --verbose --print-certs "$1")
printf '%s\n' "$report"
mapfile -t fingerprints < <(sed -nE 's/^Signer #[0-9]+ certificate SHA-256 digest: ([0-9a-fA-F]+)$/\1/p' <<< "$report")
[[ ${#fingerprints[@]} == 1 && ${fingerprints[0]} =~ ^[a-fA-F0-9]{64}$ ]] || exit 1
expected=${2//:/}
if [[ -n "$2" && "${fingerprints[0],,}" != "${expected,,}" ]]; then
  echo "::error::Certificado diferente do esperado"
  exit 1
fi
