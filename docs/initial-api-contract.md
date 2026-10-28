# Contrato inicial de áudio e métricas — Sprint 1

## Aquisição PCM confirmada

| Campo | Valor |
| --- | --- |
| Codificação | PCM com sinal (`PCM_SIGNED`) |
| Tamanho da amostra | 16 bits |
| Ordem dos bytes | little-endian |
| Canais | mono (1) |
| Taxa de amostragem | 48.000 Hz |

Cada amostra ocupa dois bytes e representa um inteiro assinado entre `-32768` e `32767`. O backend a normaliza dividindo por `32768.0`, resultando no intervalo `[-1.0, 1.0)`.

O contrato define os dados digitais recebidos; ainda não fixa o transporte entre ESP32 e backend. A escolha entre HTTP, MQTT ou streaming será registrada separadamente.

## Métricas de uma janela

O backend será a única fonte de cálculo de métricas. Clientes web e mobile não recalculam RMS, pico ou FFT.

```ts
interface AcousticMetrics {
  sampleRateHz: number
  sampleCount: number
  durationMs: number
  rms: number
  rmsDbfs: number | null
  peak: number
  peakDbfs: number | null
  calibrated: false
  synthetic: boolean
}
```

- `rms` e `peak` são amplitudes lineares normalizadas.
- `rmsDbfs = 20 * log10(rms)` e `peakDbfs = 20 * log10(peak)`.
- Em silêncio digital, os campos em dBFS são `null`; `0 dBFS` não significa silêncio.
- `calibrated` permanece `false`: dBFS não é dB SPL.
- `synthetic` é obrigatório para dados de gerador/fixture da Sprint 1.

Para uma senoide de 1 kHz, amplitude 0,5, 48 kHz, uma janela que contenha número inteiro de ciclos deve resultar aproximadamente em RMS `0,3536` (`-9,03 dBFS`) e pico `0,5` (`-6,02 dBFS`).

## Rotas de demonstração

| Método | Rota | Perfil | Finalidade |
| --- | --- | --- | --- |
| `POST` | `/api/dev/demo/sessions` | `dev` | Cria e persiste uma sessão sintética configurável, segmentada em janelas PCM. |
| `POST` | `/api/ingestion/sessions` | todos | Abre uma sessão para um dispositivo provisionado. |
| `POST` | `/api/ingestion/sessions/{sessionId}/windows` | todos | Recebe uma janela PCM Base64 e persiste suas métricas. |
| `POST` | `/api/ingestion/sessions/{sessionId}/complete` | todos | Fecha uma sessão de ingestão. |
| `GET` | `/api/sessions/{sessionId}/measurements` | todos | Retorna janelas e indicadores derivados da sessão. |

As janelas do simulador retornam `synthetic: true`, `calibrated: false` e `quality: "SYNTHETIC"`. O endpoint de demonstração não existe nos perfis que não sejam `dev`; ele não substitui a entrada de ingestão. As regras de ingestão, sequência e indicadores experimentais estão em [Ingestão PCM e indicadores](./pcm-ingestion-and-dashboard-analysis.md).

## Espectro e energia por bandas

Antes da FFT, o backend remove a média da janela (offset DC) e aplica uma janela de Hann simétrica. A FFT produz somente o semiespectro positivo, de `0 Hz` até Nyquist. A magnitude é normalizada pelo ganho coerente da janela; portanto, a magnitude de uma senoide centrada em um bin se aproxima de sua amplitude de pico original.

A magnitude é normalizada pelo ganho coerente da janela, enquanto a potência é normalizada pela soma dos quadrados da janela; assim, a potência total de uma senoide corresponde aproximadamente ao quadrado do seu RMS, mesmo com Hann. As bandas somam essa potência. As bandas iniciais são: `20–250 Hz`, `250–2000 Hz`, `2000–8000 Hz` e `8000–20000 Hz`. Seus limites superiores são limitados automaticamente à frequência de Nyquist real. Esses valores continuam sendo grandezas digitais relativas, não dB SPL.
