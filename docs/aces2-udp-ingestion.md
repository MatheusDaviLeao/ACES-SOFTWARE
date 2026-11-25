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
uint32 magic       big-endian, identificador hexadecimal de 32 bits
uint32 sequence    big-endian
uint16 frame_count big-endian
uint16 flags       big-endian
uint32 frames[]    little-endian, cada word {right_s16,left_s16}
```

Os quatro primeiros bytes de **cada** datagrama são o MAGIC já transmitido pelo
ACES2. O backend o normaliza em oito dígitos hexadecimais: por exemplo, o valor
`0x0000002A` é associado ao dispositivo cujo MAGIC UDP é `0000002A`. O
adaptador valida o identificador, tamanho e sequência, encontra o dispositivo
correspondente e, pelo vínculo do dispositivo com o local, grava a sessão no
dashboard correto. Seleciona o canal configurado (`LEFT` por padrão), agrupa
4.800 amostras em uma janela mono de 100 ms e usa a mesma
`MeasurementIngestionService` da API HTTP. O PCM bruto fica apenas na memória
até a janela ser analisada; não é salvo no banco.

Com `ACES_YAMNET_ENABLED=true` e o modelo provisionado, essas mesmas janelas
também alimentam um buffer circular de classificação por dispositivo. O YAMNet
recebe 0,96 s de áudio a 16 kHz a cada 0,48 s, em uma tarefa assíncrona. O
buffer é limitado e não aumenta com a duração da sessão; os eventos só são
gravados quando terminam, depois de 2 s sem nova detecção compatível.

Uma lacuna curta de até 16 datagramas UDP é preenchida com silêncio para
preservar a linha do tempo e a janela correspondente recebe qualidade
`MISSING`. Lacunas maiores preservam a sessão, mas descartam a janela parcial e
registram uma descontinuidade para não gerar milhares de janelas artificiais.
Somente um reinício da sequência do ESP32, 10 minutos sem tráfego ou 24 horas
de captura contínua encerram uma sessão. UDP não confirma entrega: os
contadores do ESP32 e a qualidade das janelas ainda devem ser acompanhados.

## Habilitação local

1. Cadastre pelo painel administrativo o dispositivo da FPGA e anote o seu
   **MAGIC UDP** de oito dígitos hexadecimais.
2. Inicie o backend definindo a configuração abaixo. O IP é opcional, porém
   recomendado em uma LAN controlada para aceitar somente o ESP32 esperado.

```sh
ACES_UDP_INGESTION_ENABLED=true \
ACES_UDP_SOURCE_ADDRESS=192.168.1.50 \
docker compose up --build
```

3. No app Android do ACES2, configure o IP e a porta do backend e preencha o
   campo **MAGIC** com o mesmo valor hexadecimal exibido pelo painel, sem
   alterar o firmware. Por exemplo, para `MAGIC UDP: 0x0000002A`, informe
   `0000002A` no app.

O Docker publica `5000/udp`. Libere essa porta no firewall somente para a rede
local do equipamento. O adaptador fica desligado por padrão e não abre a porta
sem as variáveis acima.

## Limites atuais

- O MAGIC identifica o dispositivo, mas não é autenticação criptográfica. Um
  equipamento na mesma rede poderia forjar o código de outro dispositivo.
- A origem por IP é proteção de rede local, não autenticação criptográfica.
- A escolha entre canal esquerdo e direito é configurável; confirme o canal
  físico conectado à UM2 antes de analisar uma sessão.
- Os indicadores continuam digitais e experimentais em dBFS. Esta integração
  não calibra o microfone nem converte os resultados em dB SPL.
