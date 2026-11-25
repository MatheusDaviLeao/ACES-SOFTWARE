# Classificação de eventos sonoros (YAMNet)

Ela não substitui os dashboards acústicos existentes: intensidade e espectro continuam sendo calculados pelo pipeline DSP atual.

## Fluxo temporário de vídeo

1. Um administrador abre **Painel técnico → Vídeo simulado** e importa um vídeo de até 100 MB e 3 minutos.
2. O backend usa FFmpeg para extrair PCM estéreo 48 kHz e imediatamente apaga o vídeo temporário.
3. O mesmo adaptador previsto para a captura futura converte o PCM para `float32`, mono, 16 kHz.
4. O YAMNet ONNX estima classes de áudio em janelas temporais.
5. Apenas classes selecionadas são condensadas em eventos. Há evento somente quando o escore experimental é pelo menos 0,50 em dois quadros adjacentes; trechos consecutivos são unidos.
6. Persistem apenas descrições, tempos e escores do evento. Não persistem vídeo, áudio bruto, PCM, transcrição ou identificação de pessoas.

Os resultados pertencem a um ambiente interno de simulação, oculto do catálogo,
dos locais monitorados e do gerenciamento de dispositivos. Portanto, importar
um vídeo jamais adiciona sessões, eventos ou métricas a um local real.

## Categorias selecionadas

- Alarmes/sirenes e bipes eletrônicos;
- equipamentos e motores;
- obras e ferramentas;
- latidos;
- choro infantil e gritos;
- conversas/pessoas;
- trânsito;
- descarga;
- música.

São hipóteses automáticas do modelo, não medições nem diagnóstico. Em especial, o sistema não rotula secador de cabelo como secador de mãos.

## Acesso e evolução

Por enquanto, os endpoints e a interface de eventos são exclusivos de `ADMIN`. Moderadores, analistas, gerentes e usuários comuns não recebem as descrições.
## Captura Wi-Fi em tempo real

Quando o YAMNet e a ingestão UDP estão habilitados, a classificação é executada
em paralelo à captura real. Para cada dispositivo, o backend mantém somente uma
janela circular mono de 0,96 s a 16 kHz; a cada 0,48 s o modelo recebe uma
nova janela. O PCM antigo é descartado logo após esse uso, portanto uma sessão
de horas não cresce o consumo de memória.

O detector abre um episódio após duas detecções compatíveis e só o persiste
quando a classe fica ausente por mais de 2 s (ou quando a sessão é encerrada).
Assim, um choro contínuo gera uma única ocorrência com sua duração total, em
vez de uma notificação por quadro. A inferência ocorre fora da thread UDP em
uma fila limitada; se a máquina não acompanhar o fluxo, quadros antigos podem
ser descartados e um aviso é registrado, sem interromper os dashboards DSP.

O modelo e o mapa de classes são provisionados conforme [backend/models/README.md](../../backend/models/README.md). O limiar e o conjunto de classes devem ser revisados com clipes anotados antes de qualquer uso interpretativo.
