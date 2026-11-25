# Dashboards acústicos e eventos YAMNet

Este documento descreve o que os dashboards do ACES exibem e como o modelo
YAMNet alimenta os eventos sonoros. Métricas DSP descrevem o sinal PCM; YAMNet
indica possíveis fontes sonoras. Nenhum resultado mede conforto ou diagnóstico.

## Origem dos dados

```text
ACES2 via Wi-Fi/UDP ou vídeo simulado
  -> PCM mono 48 kHz / 16 bits
  -> métricas DSP por janela de 100 ms
  -> reamostragem mono 16 kHz
  -> YAMNet em janelas de 0,96 s
```

Na captura real, o MAGIC UDP identifica o dispositivo e seu local. Vídeos
simulados pertencem a um ambiente interno isolado e nunca a um local real. PCM,
áudio e vídeo não são armazenados; somente métricas, agregados e eventos.

## Captura atual

Uma sessão ativa é consultada a cada cinco segundos.

| Bloco | Informação |
| --- | --- |
| Estado e contexto | Status, janelas, duração, taxa de amostragem e qualidade |
| Indicadores | RMS, pico, variação e banda com maior energia |
| Intensidade no tempo | RMS e pico por janela |
| Espectro | Potência digital por banda da última janela |
| Tonalidade e atividade | Tons persistentes e período mais ativo |
| Sons identificados | Tempo estimado por categoria YAMNet |
| Eventos YAMNet | Episódios e estado em andamento, exclusivo de `ADMIN` |

RMS e pico são exibidos em dBFS, unidade digital relativa ao máximo do sinal.
Sem calibração do microfone, dBFS não é dB SPL.

| Banda | Faixa |
| --- | --- |
| Baixa | 20–250 Hz |
| Média | 250–2.000 Hz |
| Alta | 2.000–8.000 Hz |
| Muito alta | 8.000–20.000 Hz |

Potência por banda é uma medida digital (`amplitude²`), não volume percebido.

## Histórico

O histórico usa o período escolhido e agrega RMS médio e pico máximo por minuto.
Também exibe o gráfico **Sons identificados**: cada barra representa o tempo
estimado de uma categoria YAMNet. Episódios sobrepostos da mesma categoria são
unidos; categorias distintas podem ocorrer simultaneamente. Ausência de dados
significa ausência de janelas armazenadas, não que o local foi silencioso.

## Eventos YAMNet

O YAMNet produz escores para 521 classes. O ACES agrupa classes selecionadas:

| Grupo | Exemplos |
| --- | --- |
| Alarmes e sinais | Sirene, alarme de fumaça e incêndio |
| Bipes | Bipe eletrônico |
| Equipamentos e motores | Motor, aspirador, liquidificador, secador de cabelo |
| Obras | Ferramenta elétrica, furadeira, martelete |
| Pessoas e animais | Latido, choro infantil, gritos, conversa e multidão |
| Ambiente | Trânsito, descarga e música |

Uma classificação é uma hipótese acústica: “motor” não confirma qual aparelho
estava presente.

### Regra temporal

1. O escore deve atingir o limiar experimental (padrão `0,50`).
2. Duas detecções compatíveis confirmam o evento.
3. A captura atual mostra o episódio como **em andamento** e atualiza duração.
4. Ausências de até dois segundos não encerram o episódio.
5. Após mais de dois segundos sem a classe, o episódio é fechado e persistido
   uma única vez com a duração final.

Portanto, um motor contínuo aparece durante sua ocorrência e entra no histórico
como uma única ocorrência consolidada ao terminar.

## Limites

- Descrições detalhadas são exclusivas de `ADMIN`.
- O resultado não certifica um local nem determina conforto individual.
- Categorias, limiares e regras temporais precisam de validação com gravações
  anotadas antes de uso interpretativo ou de pesquisa.
