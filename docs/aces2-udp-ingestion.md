# Ingestão Wi-Fi do ACES2

O backend aceita diretamente o protocolo UDP emitido pelo firmware em
`ACES2/software/esp32/main/main.c`. O receptor Python não é necessário para
alimentar os dashboards e o firmware ESP32 validado permanece inalterado.

```text
UM2 → FPGA → SPI → ESP32 → Wi-Fi/UDP → adaptador UDP ACES → análise PCM → dashboard
```

## Protocolo aceito

O datagrama é exatamente o do ACES2:

```text
uint32 magic       big-endian, 0x41434553 ("ACES")
uint32 sequence    big-endian
uint16 frame_count big-endian
uint16 flags       big-endian
uint32 frames[]    little-endian, cada word {right_s16,left_s16}
```

O adaptador valida magic, tamanho e sequência. Seleciona o canal configurado
(`LEFT` por padrão), agrupa 4.800 amostras em uma janela mono de 100 ms e usa a
mesma `MeasurementIngestionService` da API HTTP. O PCM bruto fica apenas na
memória até a janela ser analisada; não é salvo no banco.

Uma lacuna curta de datagramas UDP é preenchida com silêncio para preservar a
linha do tempo e a janela correspondente recebe qualidade `MISSING`. Lacunas
superiores a 16 datagramas, ou reinício da sequência do ESP32, fecham a sessão
atual e abrem outra. UDP não confirma entrega: os contadores do ESP32 e a
qualidade das janelas ainda devem ser acompanhados.

## Habilitação local

1. Cadastre pelo painel administrativo o dispositivo da FPGA e anote seu ID.
2. Inicie o backend definindo a configuração abaixo. O IP é opcional, porém
   recomendado em uma LAN controlada para aceitar somente o ESP32 esperado.

```sh
ACES_UDP_INGESTION_ENABLED=true \
ACES_UDP_DEVICE_ID=1 \
ACES_UDP_SOURCE_ADDRESS=192.168.1.50 \
docker compose up --build
```

3. No ACES2, configure em `software/esp32/main/wifi_config.h` o IP da máquina
   que executa o backend e a porta `5000`:

```c
#define ACES2_UDP_DEST_IP "192.168.1.10"
#define ACES2_UDP_DEST_PORT 5000
```

O Docker publica `5000/udp`. Libere essa porta no firewall somente para a rede
local do equipamento. O adaptador fica desligado por padrão e não abre a porta
sem as variáveis acima.

## Limites atuais

- Cada execução recebe um dispositivo configurado por `ACES_UDP_DEVICE_ID`; o
  protocolo ACES2 atual não contém identificador de dispositivo.
- A origem por IP é proteção de rede local, não autenticação criptográfica.
- A escolha entre canal esquerdo e direito é configurável; confirme o canal
  físico conectado à UM2 antes de analisar uma sessão.
- Os indicadores continuam digitais e experimentais em dBFS. Esta integração
  não calibra o microfone nem converte os resultados em dB SPL.
