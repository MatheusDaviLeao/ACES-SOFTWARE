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

## EfficientAT MN04 — modelo paralelo

Execute `bash backend/scripts/fetch-efficientat-model.sh` para baixar o modelo ONNX (aproximadamente 8,5 MB); o script valida o SHA-256 antes de instalá-lo. O arquivo ONNX é ignorado pelo Git. O mapa `audioset_class_map_527.csv` é versionado e contém as 527 classes AudioSet; os índices de exibição são associados aos do YAMNet por identificador AudioSet, não por posição.

O arquivo é a exportação `efficientat-mn04-3s.onnx` de [volutora-sound-models](https://huggingface.co/arnoldatse/volutora-sound-models/tree/12b86f0), feita a partir dos pesos `mn04_as_mAP_432.pt` do projeto [EfficientAT](https://github.com/fschmid56/EfficientAT), copyright Florian Schmid, licença MIT. SHA-256: `db3ae00d161763be541d2af53aa72c44f42cd9bcd7bd63d652aaa684fb436749`.

No Compose, `ACES_EFFICIENTAT_ENABLED` habilita o modelo por padrão. Ele recebe PCM mono convertido de 48 para 32 kHz em janelas de 3 segundos, com atualização de 1 segundo. Os cortes `ACES_EFFICIENTAT_THRESHOLD` e `ACES_YAMNET_THRESHOLD` são independentes e ambos começam em 0,15; os escores dos dois modelos não são necessariamente calibrados da mesma forma. As descrições indicam possibilidades, não identificação verificada da fonte.
O processamento não armazena vídeos, WAVs, PCM bruto, transcrições ou identificação de pessoas.
