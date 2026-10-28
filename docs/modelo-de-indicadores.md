# Modelo de indicadores do ACES

## Objetivo da plataforma

O ACES busca caracterizar quantitativamente ambientes acústicos comerciais por meio da análise de intensidade sonora, variações temporais, eventos abruptos e componentes espectrais, disponibilizando indicadores potencialmente relevantes à sensibilidade auditiva de pessoas autistas. A plataforma complementa essas medições com avaliações perceptivas voluntárias, permitindo investigar a relação entre as características físicas do som e as experiências individuais dos usuários.

O sistema não diagnostica TEA, não mede dB SPL sem calibração metrológica validada e não classifica estabelecimentos como universalmente adequados, bons ou ruins.

## Camada 1 — caracterização objetiva

Esta é a funcionalidade principal do ACES e funciona independentemente de avaliações de usuários. Seus indicadores descrevem o sinal e seu contexto sem atribuir julgamento de adequação.

| Indicador | Apresentação pretendida | Situação no software |
| --- | --- | --- |
| Intensidade sonora | Evolução do RMS e pico durante a sessão, em dBFS enquanto não houver calibração | RMS e pico por janela implementados |
| Eventos abruptos | Quantidade, timestamps e critério de detecção | Regra experimental implementada; requer validação com sinais reais |
| Variação de intensidade | `P90 − P10` de RMS, com intervalo e quantidade de janelas informados | Implementado no backend; requer duas ou mais janelas |
| Frequências predominantes | Espectro e distribuição energética por bandas | FFT e bandas implementadas; dashboard exibe bandas |
| Sons tonais persistentes | Frequência, duração e regra de persistência de componentes tonais | Até cinco picos espectrais locais por janela; regra experimental implementada e requer validação com sinais reais |
| Períodos de maior atividade | Faixas de horário com intensidade e/ou eventos mais elevados | Implementado por agrupamento de minuto; requer sessão longa |

Os indicadores devem informar a procedência e a qualidade dos dados — por exemplo, `synthetic`, `calibrated`, formato de aquisição e lacunas. A interface não deve preencher indicadores ausentes com valores estimados nem apresentar eventos ou tonalidades antes que as regras correspondentes tenham sido implementadas e validadas.

Uma síntese textual só pode descrever o que foi efetivamente calculado. Depois da implementação dos detectores, um formato possível é: “Durante a sessão, foram observadas variações frequentes de intensidade, 12 eventos sonoros abruptos e um componente tonal persistente próximo de 4 kHz.” A frase precisa sempre estar vinculada aos parâmetros e ao período analisado.

## Camada 2 — avaliações perceptivas voluntárias (planejada; não implementada)

Esta camada registrará relatos voluntários de participantes separadamente das medições físicas. Ela complementará — e não substituirá — a avaliação pública já planejada para cada local:

- uma nota geral de **1 a 5 estrelas**;
- um comentário textual **opcional**;
- respostas perceptivas específicas sobre o ambiente acústico.

Em vez de uma pergunta genérica sobre conforto, o instrumento deverá permitir avaliar separadamente aspectos como:

- intensidade sonora percebida;
- frequência de ruídos inesperados;
- presença de sons repetitivos;
- dificuldade de conversar devido ao ruído de fundo.

Cada dimensão deverá usar a mesma escala ordinal de cinco opções, apresentada em linguagem simples:

| Valor | Rótulo exibido |
| --- | --- |
| 1 | Péssimo |
| 2 | Ruim |
| 3 | Normal |
| 4 | Bom |
| 5 | Excelente |

A interface deve deixar claro o objeto avaliado em cada pergunta. Por exemplo, “Como você avalia a intensidade sonora deste ambiente?” não equivale a afirmar que o local é bom ou ruim em sentido universal. Para dimensões formuladas negativamente, como ruídos inesperados, a redação e a interpretação da escala deverão ser testadas para evitar ambiguidade.

Essas respostas poderão ser relacionadas às características acústicas observadas no mesmo contexto, criando a pergunta de pesquisa: **quais características objetivas do ambiente apresentam maior associação com o desconforto relatado pelos participantes?** Essa abordagem é compatível com estudos de *soundscapes*, que analisam as propriedades do som e a forma contextual e individual como ele é vivenciado.

A Camada 2 não será usada para transformar relatos individuais em diagnóstico, norma clínica ou rótulo absoluto de um estabelecimento. Antes de ser desenvolvida, requer definição do protocolo de pesquisa, consentimento informado, minimização de dados pessoais, critérios de acesso e revisão ética aplicável.

## Relação entre as camadas

As duas camadas possuem finalidades diferentes e devem permanecer distinguíveis na interface e no modelo de dados:

```text
Camada 1: medições físicas e regras de processamento
           ↓ associação por sessão, período e contexto
Camada 2: relatos perceptivos voluntários
           ↓ análise exploratória, sem causalidade presumida
Resultado: investigação da relação entre ambiente medido e experiência relatada
```

Nenhuma resposta perceptiva é necessária para calcular indicadores da Camada 1; nenhuma métrica objetiva, isoladamente, permite inferir a experiência de uma pessoa.
