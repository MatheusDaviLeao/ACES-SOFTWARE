# Ingestão PCM e indicadores de dashboard

## Finalidade

O backend é a única fonte de cálculo de métricas e indicadores da Camada 1. Clientes web e mobile apenas apresentam respostas da API; não recalculam RMS, pico, FFT, variação, eventos ou tonalidade.

Cada janela recebida usa o formato já definido: PCM com sinal, 16-bit, mono, little-endian e 48 kHz. O payload é recebido inicialmente em Base64 por HTTP para facilitar a integração e o diagnóstico da cadeia ESP32–backend. O formato de transporte poderá evoluir depois de medições de vazão e latência.

## Fluxo de ingestão

```text
Dispositivo provisionado
  → POST /api/ingestion/sessions
  → POST /api/ingestion/sessions/{id}/windows (PCM Base64)
  → decodificação PCM → RMS, pico, FFT, bandas, frequência dominante e picos tonais
  → persistência de janela e indicadores derivados da sessão
  → GET /api/sessions/{id}/measurements
```

### Rotas

| Método | Rota | Finalidade |
| --- | --- | --- |
| `POST` | `/api/ingestion/sessions` | Abre uma sessão para um `deviceId` já cadastrado. |
| `POST` | `/api/ingestion/sessions/{sessionId}/windows` | Recebe uma janela PCM Base64 e retorna suas métricas. |
| `POST` | `/api/ingestion/sessions/{sessionId}/complete` | Fecha a sessão. |
| `GET` | `/api/sessions/{sessionId}/measurements` | Retorna janelas e o resumo para o dashboard. |

Exemplo da abertura:

```json
{ "deviceId": 1, "startedAt": "2026-10-28T12:00:00Z" }
```

Exemplo de uma janela:

```json
{
  "sequence": 1,
  "capturedAt": "2026-10-28T12:00:00Z",
  "pcmBase64": "AACAgP9/..."
}
```

O serviço rejeita janelas fora de sequência, sessões fechadas, Base64 inválido, payloads vazios ou PCM maior que 2 MB. A sequência começa em 1 e precisa ser contínua. Esta regra torna duplicação e perda visíveis ao emissor em vez de silenciá-las; a política de recuperação/retransmissão continua sendo responsabilidade do protocolo de aquisição.

PCM bruto não é persistido neste MVP. São persistidos os metadados, RMS, pico, bandas, frequência dominante, picos tonais candidatos e a marca de evento abrupto. Retenção de áudio bruto exige uma decisão explícita de custo, segurança e privacidade.

## Indicadores derivados

| Indicador | Regra atual | Limite |
| --- | --- | --- |
| Variação de intensidade | `P90 − P10` dos valores RMS dBFS não silenciosos | Requer ao menos duas janelas; não é dB SPL. |
| Evento abrupto | `pico dBFS − RMS dBFS ≥ 8 dB` em uma janela | Limiar experimental; deve ser validado em sinais reais. |
| Frequência dominante | Maior magnitude da FFT unilateral após remoção de DC e janela de Hann | Não equivale, por si só, a um tom perceptível. |
| Componente tonal persistente | Três ou mais janelas consecutivas com picos espectrais locais correspondentes dentro de 25 Hz | São considerados até cinco picos por janela, com magnitude normalizada mínima de 0,03; regra exploratória que requer validação com dados reais. |
| Períodos de maior atividade | Janelas agrupadas por minuto, com RMS dBFS médio e contagem de eventos | Sessões curtas produzem somente um período. |

Essas regras são indicadores técnicos, não limites clínicos nem avaliação de conforto. O dashboard deve exibir esse caráter experimental e não inferir a experiência de uma pessoa a partir delas.

## Simulador de desenvolvimento

`POST /api/dev/demo/sessions` existe somente no perfil `dev` e aceita opcionalmente:

```json
{
  "baseFrequencyHz": 1000,
  "amplitude": 0.5,
  "durationMs": 15000,
  "windowDurationMs": 100,
  "frequencyVariationHz": 200,
  "amplitudeVariation": 0.2,
  "abruptEventEveryWindows": 20,
  "tonalFrequencyHz": 4000,
  "tonalAmplitude": 0.15
}
```

Todos os campos são opcionais. Sem corpo, o simulador produz 15 segundos de senoide de 1 kHz e amplitude 0,5, segmentada em janelas de 100 ms. O sinal é convertido em PCM e enviado à mesma pipeline usada pela ingestão, portanto pode exercitar variação temporal, duração, eventos e análise de sessão sem substituir a validação com hardware.

O simulador valida as combinações antes de criar a sessão: as frequências, inclusive sua variação, devem ficar abaixo de Nyquist; e a maior amplitude possível da componente base (`amplitude × (1 + amplitudeVariation)`) somada à amplitude do tom adicional deve ser no máximo `0,95`. Essa margem evita recorte do PCM, que criaria harmônicos inexistentes e alteraria RMS, pico, espectro, eventos e tonalidade. Configurações incompatíveis retornam `400 Bad Request` e não gravam uma sessão.

## Atualização em tempo real

É uma boa ideia para acompanhar uma sessão em andamento, desde que seja tratada como visualização progressiva e não como diagnóstico instantâneo. A API já suporta esse caminho: o dispositivo envia janelas sequenciais e o cliente pode consultar a sessão ativa após cada lote ou usar polling com intervalo moderado (por exemplo, 1–5 segundos).

Para a primeira integração, recomenda-se HTTP por blocos e polling. WebSocket ou Server-Sent Events só devem ser adicionados quando a medição de latência, número de clientes e custo de consultas justificar a complexidade. O frontend deve marcar períodos ainda incompletos e não concluir tonalidade persistente até existir número suficiente de janelas.

## Evolução do esquema

O esquema é versionado com Flyway. Em bancos novos, `V1__initial_schema.sql` cria as tabelas e `V2__backfill_dashboard_analysis_columns.sql` aplica as colunas necessárias à análise do dashboard. Em um banco já criado antes dessa versão, o Flyway estabelece a linha de base na versão 1 e executa a V2; as cláusulas `IF NOT EXISTS` preservam as colunas que já tenham sido criadas manualmente durante o desenvolvimento. Novas alterações de esquema devem ser adicionadas como uma nova migração versionada, nunca por `ddl-auto=update`.
