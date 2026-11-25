# YAMNet ONNX — provisionamento local

Este diretório contém os artefatos externos usados apenas pelo classificador opcional do backend.
O arquivo `yamnet.onnx` não é versionado; ele é montado pelo Docker em `/opt/aces/models`.

## Artefatos selecionados

- Modelo: `audiomagic/yamnet-onnx`, revisão `f25b741`, licença Apache-2.0.
- Origem: <https://huggingface.co/audiomagic/yamnet-onnx>
- Entrada confirmada: waveform mono `float32`, 16 kHz, faixa aproximada `[-1, 1]`.
- Saída usada: `output_0`, matriz `[quadros, 521]` de escores independentes.
- Mapa de classes: `yamnet_class_map.csv`, baseado no mapa oficial do YAMNet/AudioSet.

SHA-256 verificado no provisionamento local atual:

```text
yamnet.onnx               d3835ffbbd4a1bb3e777f0ca217b5007907f5171dd5d17c4236b95b2af8f908e
yamnet_class_map.csv      cdf24d193e196d9e95912a2667051ae203e92a2ba09449218ccb40ef787c6df2
```

Para provisionar novamente, execute `backend/scripts/fetch-yamnet-model.sh` a partir da raiz do repositório.
O processamento não armazena vídeos, WAVs, PCM bruto, transcrições ou identificação de pessoas.
