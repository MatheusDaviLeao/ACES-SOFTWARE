# Fase 4 planejada — avaliação pública e dimensões perceptivas

> Este documento é uma especificação de produto para implementação futura. Não cria comportamento no aplicativo atual.

## Fluxo proposto

Ao avaliar um local, a pessoa poderá enviar no mesmo formulário:

1. nota geral de 1 a 5 estrelas;
2. comentário opcional;
3. respostas sobre características acústicas percebidas.

As dimensões inicialmente previstas são intensidade sonora, ruídos inesperados, sons repetitivos e dificuldade para conversar devido ao ruído de fundo. Cada uma terá cinco opções: `Péssimo`, `Ruim`, `Normal`, `Bom` e `Excelente`.

## Princípios

- Estrelas continuam sendo uma avaliação geral do local; não são calculadas pelo dashboard.
- As dimensões perceptivas são relatos subjetivos e não substituem métricas físicas.
- As respostas precisam informar claramente o que está sendo avaliado para evitar escala ambígua, principalmente em perguntas com redação negativa.
- A associação com dados acústicos só poderá ocorrer por local, período e contexto compatíveis; ela é exploratória e não prova causalidade.
- A coleta para pesquisa deve ser voluntária, com consentimento informado, finalidade explícita, minimização de dados e política de retenção definida.
- Nenhum algoritmo futuro deve diagnosticar pessoas ou emitir certificação automática de adequação do local.

## Itens a decidir antes de implementar

- Texto final e orientação de cada pergunta.
- Se a escala será semanticamente invertida em dimensões negativas ou se a pergunta será redigida de modo positivo.
- Se a pessoa pode pular dimensões, alterar respostas e apagar seu relato.
- Janela temporal usada para associar a resposta a uma sessão acústica.
- Separação entre avaliações destinadas à comunidade e respostas disponibilizadas para pesquisa.
- Requisitos éticos, consentimento e acesso aos dados.
