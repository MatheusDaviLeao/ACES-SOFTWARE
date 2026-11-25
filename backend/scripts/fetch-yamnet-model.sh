#!/usr/bin/env bash
set -euo pipefail

model_dir="backend/models"
mkdir -p "$model_dir"
curl --fail --location --retry 2 --output "$model_dir/yamnet.onnx" \
  https://huggingface.co/audiomagic/yamnet-onnx/resolve/main/yamnet.onnx
curl --fail --location --retry 2 --output "$model_dir/yamnet_class_map.csv" \
  https://huggingface.co/audiomagic/yamnet-onnx/resolve/main/yamnet_class_map.csv
sha256sum "$model_dir/yamnet.onnx" "$model_dir/yamnet_class_map.csv"
