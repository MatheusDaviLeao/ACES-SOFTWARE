#!/usr/bin/env bash
set -euo pipefail

model_dir="$(cd "$(dirname "$0")/../models" && pwd)"
temporary_model="$(mktemp "$model_dir/.efficientat-mn04.XXXXXX")"
trap 'rm -f "$temporary_model"' EXIT
curl --fail --location --retry 2 --output "$temporary_model" \
  https://huggingface.co/arnoldatse/volutora-sound-models/resolve/12b86f0/efficientat-mn04-3s.onnx
printf '%s  %s\n' 'db3ae00d161763be541d2af53aa72c44f42cd9bcd7bd63d652aaa684fb436749' "$temporary_model" | sha256sum --check --status
mv "$temporary_model" "$model_dir/efficientat-mn04-3s.onnx"
printf 'EfficientAT MN04 instalado e verificado em %s\n' "$model_dir"
