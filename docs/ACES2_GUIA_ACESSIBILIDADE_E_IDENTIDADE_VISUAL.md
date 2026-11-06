# ACES 2 — Guia de acessibilidade, UX e identidade visual

> **Documento de referência para a equipe e para o Codex**  
> Projeto: ACES 2 — sistema de caracterização acústica de estabelecimentos, com foco em apoiar escolhas informadas de pessoas autistas.  
> Status: **proposta de design para implementação e validação com usuários**, não certificação de acessibilidade nem estudo clínico.

## 1. Objetivo e princípio central

Desenvolver uma interface web responsiva que permita **encontrar estabelecimentos, compreender suas características acústicas e consultar medições** sem exigir conhecimento de eletrônica ou processamento digital de sinais.

O design deve ser **adulto, sóbrio, previsível, legível e personalizável**. Não existe uma cor, contraste ou organização ideal para todas as pessoas autistas. Oferecer alternativas e conduzir testes com usuários é mais justificável do que supor preferências universais.

**Prioridade do produto:** primeiro a interface pública web (React + TypeScript + Vite), seguida pelo painel do gestor e, posteriormente, pelo aplicativo React Native + Expo. A proposta visual deve ser implementável com Tailwind CSS e respeitar os contratos da API Spring Boot.

## 2. Fundamentação: evidências versus decisões de design

| Referência | O que apoia | Limite / cuidado |
|---|---|---|
| **AASPIRE Web Accessibility Guidelines** (Raymaker et al., 2019) | Navegação consistente, menor excesso visual, texto claro e preciso, ícones com rótulos, opção de temas e tamanhos de texto, participação de adultos autistas | O estudo avaliou um site específico; não define uma estética universal nem prova que azul seja ideal |
| **W3C — Making Content Usable for People with Cognitive and Learning Disabilities** | Hierarquia clara, mecanismos para localizar conteúdo, consistência, ajuda contextual, personalização e testes reais com usuários | É orientação complementar; não substitui o cumprimento dos critérios normativos WCAG |
| **WCAG 2.2** | Critérios verificáveis de contraste, navegação por teclado, foco, estrutura, rótulos e controle de animação/atualização | Conformidade exige verificação da interface implementada, não apenas escolha de cores |

AASPIRE descreve **preferências divergentes de contraste** entre participantes: tons suaves podem beneficiar algumas pessoas, mas prejudicar usuários que precisam de contraste elevado. Por isso o ACES deverá disponibilizar múltiplos temas sem sacrificar legibilidade. O trabalho também recomenda evitar movimentos e elementos decorativos que não transmitam informação. [1]

O W3C recomenda organização consistente e participação de usuários na pesquisa e nos testes. [2]

**Não afirmar:** “esta paleta é cientificamente comprovada para autistas”, “este ambiente é seguro para autistas”, “nível sonoro alto indica necessariamente desconforto”. O ACES fornece indicadores objetivos, **não uma medida clínica universal de incômodo**.

## 3. Princípios de UX obrigatórios

1. **Navegação previsível:** menu, busca e ação de retorno em locais consistentes; breadcrumbs quando úteis.
2. **Linguagem concreta:** “Sons repentinos” com explicação adicional “aumentos rápidos do nível do sinal”; evitar jargão sem definição.
3. **Divulgação progressiva:** mostrar um resumo primeiro e manter gráficos avançados em uma área secundária.
4. **Sem poluição visual:** fundo sem textura; espaço entre cards; sombras discretas; nenhuma animação ornamental obrigatória.
5. **Ícones + texto:** não depender de um símbolo isolado para indicar uma função.
6. **Informação não apenas por cor:** sempre combinar cores com rótulos, valores, padrões ou textos.
7. **Controle do usuário:** escolha de tema; opção de reduzir movimento; pausa nas atualizações automáticas dos gráficos; escala de fonte sem quebrar layout.
8. **Acessibilidade funcional:** controle completo por teclado, foco visível, rótulos de campos, leitor de tela e mensagens de erro compreensíveis.
9. **Estados claros:** “Sem medições”, “Medição desatualizada”, “Dispositivo desconectado” e “Medição válida” são situações diferentes.
10. **Sem reproduzir áudio automaticamente:** o portal descreve o som; qualquer reprodução eventual deverá depender de ação explícita.

## 4. Identidade visual proposta: Azul Sereno

**Escolha editorial proposta, não resultado de experimento:** tons azul-petróleo e neutros, com variação clara, suave e escura. Evitar transportar para a interface a saturação e o excesso de detalhes do emblema ACES 2. O logotipo pode permanecer no cabeçalho em tamanho moderado; o dashboard deve ter linguagem própria e discreta.

### 4.1 Paleta de tokens

| Token | Claro (padrão) | Suave | Escuro |
|---|---|---|---|
| Fundo `background` | `#F5F7FA` | `#F0F4F2` | `#101B27` |
| Cards `surface` | `#FFFFFF` | `#F9FBF8` | `#1B2A39` |
| Ação `primary` | `#245B73` | `#315E6B` | `#8DC4D4` |
| Texto `text` | `#1C3040` | `#273E46` | `#EFF5F7` |
| Texto secundário `text-muted` | `#526579` | `#53676A` | `#B9CAD4` |
| Destaque suave `tint` | `#E5F1F3` | `#E2ECE9` | `#263B4B` |
| Borda `border` | `#D5E0E7` | `#C7D6D2` | `#385062` |
| Texto sobre botão primário | `#FFFFFF` | `#FFFFFF` | `#101B27` |

**Contrastes calculados (WCAG, pares específicos):** texto principal sobre o fundo: Claro ≈ **12,66:1**, Suave ≈ **10,16:1**, Escuro ≈ **15,79:1**. Texto secundário sobre cards: Claro ≈ **6,01:1**, Suave ≈ **5,74:1**, Escuro ≈ **8,67:1**. O texto dos botões primários, conforme a tabela, também supera 7:1. **Esses cálculos não certificam todos os componentes**; verificar cada combinação, incluindo hover, disabled, gráficos e foco.

**Atenção:** o tema “suave” reduz o contraste da composição visual (fundos, bordas, áreas), **não deve reduzir o contraste de texto abaixo dos critérios WCAG**. A WCAG 2.2 AA exige, em regra, contraste de pelo menos 4,5:1 para texto comum e 3:1 para texto grande; componentes gráficos essenciais e limites de controle também têm requisitos próprios. [3]

### 4.2 Tipografia, espaçamento e superfícies

- Fonte preferencial: **Inter**, com fallback para Arial / fonte sans-serif de sistema.
- Texto de corpo: **16 px** como base; linhas em torno de **1,5**; não fixar altura de caixas de texto.
- Títulos: **20–28 px**, hierarquia sem saltos arbitrários.
- Botões prioritários: alvo recomendado de **44–48 px** de altura, com texto descritivo.
- Cards: bordas leves, raio moderado (`rounded-xl`), sombra opcional e discreta.
- Espaçamento: sistema consistente de 4/8/12/16/24/32 px, sem compactar telas públicas.
- Nada de gradientes, brilho, piscadas ou múltiplas cores fortes simultâneas nos gráficos.

## 5. Arquitetura de navegação e telas

### 5.1 Interface pública (fluxo principal)

`Buscar estabelecimento → Selecionar local → Ler resumo acústico → Explorar dados detalhados (opcional) → Ajustar preferências / avaliar (opcional)`

**Tela A — Busca**
- Campo de busca com label visível, filtros simples e botão “Buscar”.
- Cards com nome, descrição curta, localização se disponível, e estado de medição.
- Não exibir “local ideal para autistas” ou ranking universal de segurança.

**Tela B — Detalhes do local (resumo)**
- Nome e descrição do estabelecimento.
- Data/hora da **última medição**, período a que os valores se referem e estado do dispositivo.
- Descrições objetivas: “3 eventos sonoros repentinos por minuto”, “Variação de nível na sessão: 8,4 dB”, conforme os dados válidos disponíveis.
- Botão secundário “Entender estas métricas” e ação “Ver gráficos detalhados”.
- Exibir aviso de limite metodológico: dados digitais relativos quando não houver calibração acústica válida; não chamar dBFS de dB SPL.

**Tela C — Detalhes acústicos**
- Evolução de nível ao longo do tempo (RMS e/ou picos).
- Eventos abruptos com instante e intervalo analisado.
- Distribuição espectral e, quando implementado e validado, componentes tonais.
- Tabela/lista com resumo dos valores, sem depender exclusivamente de gráficos.
- Legendas, eixos, unidades e intervalo de agregação sempre explícitos.

**Tela D — Preferências**
- Alternância Claro / Suave / Escuro com pré-visualização; persistir preferência localmente.
- Opção “Reduzir movimento”, respeitando também a configuração do sistema operacional.
- Controles para tamanho de texto (se implementados), acessíveis por teclado.
- Possibilidade futura de priorizar indicadores que interessam ao usuário, sem criar um diagnóstico implícito.

### 5.2 Painel do gestor

Pode concentrar mais informações por tela, mas deve manter **a mesma navegação e os mesmos tokens de design**. Priorizar status de sessão, última transmissão, indicadores acústicos, histórico e falhas. Não mostrar dado antigo como dado em tempo real.

## 6. Representação dos dados acústicos

### 6.1 Linguagem recomendada

| Evitar | Preferir |
|---|---|
| “Ambiente perigoso para autistas” | “Foram registrados 8 eventos sonoros abruptos nesta sessão.” |
| “Silêncio” com dispositivo offline | “Medição indisponível: dispositivo desconectado.” |
| “Local tranquilo / estressante” sem validação | “Nível sonoro variável no período analisado.” |
| “FFT / RMS” sem contexto | “Distribuição de frequências” / “Nível médio do sinal” + definição técnica opcional |
| Indicador verde/vermelho “adequado/inadequado” | Métricas neutras, contextualizadas e personalizáveis |

### 6.2 Gráficos acessíveis

- Usar Recharts ou a biblioteca existente; não trocar a stack sem necessidade.
- **Não** animar gráficos por padrão; evitar visualizações cintilantes.
- Mostrar sempre: título, unidade, período, data da última atualização, escala/eixos e explicação de calibração.
- Disponibilizar legenda textual ou resumo tabular para usuários que não consigam interpretar o gráfico.
- Não usar apenas a cor para distinguir séries: diferenciar por texto, espessura, estilo de traço ou pontos.
- Para valores ausentes, usar `null`/estado explícito, nunca preencher automaticamente com zero.
- Atualização periódica deve poder ser pausada; anunciar mudanças de modo não intrusivo, evitando notificações contínuas em leitores de tela.
- Nunca iniciar reprodução de som sem consentimento/ação explícita.

## 7. Implementação React + Tailwind CSS

### 7.1 Tokens semânticos

Centralizar as cores em `apps/web/src/styles/theme.css` e ativar o tema no elemento raiz (`html[data-theme="..."]`). Evitar `bg-blue-500`, `text-red-600` etc. espalhados por páginas: usar tokens semânticos.

```css
/* Exemplo de tokens; compatível com CSS convencional e utilitários Tailwind arbitrários */
:root {
  --background: #F5F7FA;
  --surface: #FFFFFF;
  --primary: #245B73;
  --on-primary: #FFFFFF;
  --text: #1C3040;
  --text-muted: #526579;
  --tint: #E5F1F3;
  --border: #D5E0E7;
}

:root[data-theme="soft"] {
  --background: #F0F4F2;
  --surface: #F9FBF8;
  --primary: #315E6B;
  --on-primary: #FFFFFF;
  --text: #273E46;
  --text-muted: #53676A;
  --tint: #E2ECE9;
  --border: #C7D6D2;
}

:root[data-theme="dark"] {
  --background: #101B27;
  --surface: #1B2A39;
  --primary: #8DC4D4;
  --on-primary: #101B27;
  --text: #EFF5F7;
  --text-muted: #B9CAD4;
  --tint: #263B4B;
  --border: #385062;
}

:focus-visible {
  outline: 3px solid var(--primary);
  outline-offset: 3px;
}

@media (prefers-reduced-motion: reduce) {
  *, *::before, *::after {
    animation-duration: 0.01ms !important;
    animation-iteration-count: 1 !important;
    transition-duration: 0.01ms !important;
    scroll-behavior: auto !important;
  }
}
```

Exemplo de uso em React + Tailwind:

```tsx
<main className="min-h-screen bg-[var(--background)] text-[var(--text)]">
  <section className="rounded-xl border border-[var(--border)] bg-[var(--surface)] p-6">
    <h1 className="text-2xl font-semibold">Características acústicas</h1>
    <p className="mt-2 text-[var(--text-muted)]">
      Consulte as medições registradas neste estabelecimento.
    </p>
    <button
      type="button"
      className="mt-4 min-h-12 rounded-lg bg-[var(--primary)] px-5 font-medium text-[var(--on-primary)]"
    >
      Ver medições
    </button>
  </section>
</main>
```

Na versão 4 do Tailwind, a equipe pode mapear esses valores com `@theme`/tokens de cor; a técnica acima não obriga migrar a configuração já existente. [4]

### 7.2 Componentes prioritários

`AppShell`, `Header`, `Navigation`, `SearchField`, `EstablishmentCard`, `MetricCard`, `MeasurementStatus`, `ChartWithSummary`, `EmptyState`, `ErrorState`, `ThemeSwitcher`, `HelpTooltip`.

Os componentes precisam de **estados visíveis**: padrão, foco, hover, carregando, indisponível e erro. O texto não pode desaparecer após zoom de navegador ou quebra de linha.

## 8. Regras sobre marca e simbolismo

O emblema ACES 2 atual é saturado e visualmente complexo. **Não replicar seus gradientes, alertas vermelho/amarelo e efeitos luminosos como linguagem geral da interface.** Utilizar uma versão simplificada no cabeçalho quando possível.

A peça de quebra-cabeça associada ao autismo é controversa em parte da comunidade autista; a AASPIRE recomenda considerar as preferências culturais e evitar símbolos que possam ser percebidos como desumanizantes. A equipe deve submeter o símbolo à avaliação de participantes, em vez de tratá-lo como representação universal. [1]

## 9. Critérios de aceitação de acessibilidade

### Critérios de implementação (verificar em cada tela)

- [ ] Todos os controles são acessíveis por teclado (Tab, Shift+Tab, Enter/Espaço quando aplicável).
- [ ] Indicador de foco bem visível; foco não escondido por cabeçalhos/overlays.
- [ ] Inputs possuem rótulos associados; mensagens de erro identificam o problema e o próximo passo.
- [ ] Contraste de texto comum ≥ 4,5:1; texto grande ≥ 3:1; demais critérios WCAG aplicáveis revisados.
- [ ] Ícones importantes têm rótulo textual; status não depende somente de cor.
- [ ] Títulos e regiões seguem hierarquia semântica (`main`, `nav`, `h1` etc.).
- [ ] Visualização funciona em celular, desktop, zoom de 200% e reflow sem perda de conteúdo.
- [ ] Tema claro, suave e escuro não quebram a leitura nem o foco.
- [ ] Redução de movimento respeita o sistema; gráficos podem ser pausados.
- [ ] Gráficos têm unidade, período, data, significado das séries e resumo textual.
- [ ] Medição ausente, offline, antiga e válida são estados distintos.
- [ ] Ausência de calibração não é omitida nem disfarçada como medição de dB SPL.
- [ ] Nenhum som é reproduzido automaticamente.

### Teste participativo com usuários (planejado)

Com consentimento, convidar participantes autistas com perfis e preferências diversas e aplicar tarefas representativas:

1. Localizar um estabelecimento na busca.
2. Identificar a data da medição mais recente.
3. Descobrir quantos eventos sonoros repentinos foram detectados.
4. Abrir a explicação de uma métrica.
5. Alternar entre temas e escolher a aparência preferida.

Registrar **sucesso, tempo, erros de navegação, necessidade de ajuda, comentários e preferência de tema**. Utilizar os relatos para alterar a interface antes de assumir que ela é intuitiva. A participação deve ser voluntária e não deve ser confundida com avaliação clínica.

## 10. Ordem recomendada de desenvolvimento

1. Criar tokens de cores e `ThemeSwitcher`, definindo o tema claro como padrão.
2. Estilizar `AppShell`, barra de navegação e componentes básicos.
3. Implementar fluxo público de busca e consulta de estabelecimento.
4. Criar cards acústicos claros, com estados vazio/indisponível/desatualizado.
5. Estilizar gráficos e resumos textuais, sem animação por padrão.
6. Aplicar verificação WCAG e testes responsivos.
7. Testar as tarefas com usuários autistas, registrar achados e corrigir problemas.
8. Reaproveitar os tokens no dashboard do gestor e, quando for a etapa apropriada, no React Native.

## 11. Instruções diretas para o Codex

- Este arquivo é **guia visual e de acessibilidade**, não solicitação de reescrever a arquitetura do ACES.
- Preservar backend Java, PostgreSQL, Spring Data JPA, API e modelos de dados existentes.
- Primeiro inspecionar a árvore de arquivos e as dependências antes de criar componentes redundantes.
- Utilizar React, TypeScript, Vite e Tailwind CSS **conforme a versão já instalada no repositório**; não migrar tecnologias sem necessidade.
- Priorizar elementos semânticos HTML e componentes reutilizáveis acessíveis.
- Não inventar dados acústicos: valores de demonstração devem ser explicitamente identificados como fictícios.
- Não implementar um “score de adequação para autistas” sem dados e validação científica.
- Manter as funcionalidades existentes; aplicar melhorias visuais de forma incremental.
- Antes de concluir, executar build, lint e testes disponíveis; reportar o que foi verificado e o que depende de teste com usuários.

## 12. Referências

1. **Raymaker, D. M. et al. (2019).** *Development of the AASPIRE Web Accessibility Guidelines for Autistic Web Users*. Autism in Adulthood, 1(2), 146–157. DOI: 10.1089/aut.2018.0020. https://pmc.ncbi.nlm.nih.gov/articles/PMC6485264/
2. **W3C WAI.** *Making Content Usable for People with Cognitive and Learning Disabilities*. https://www.w3.org/TR/coga-usable/
3. **W3C Brasil.** *Diretrizes de Acessibilidade para Conteúdo Web (WCAG) 2.2 — tradução para português*. https://www.w3c.br/traducoes/wcag/wcag22-pt-BR/index-30-10-2024.htm
4. **Tailwind CSS.** *Theme variables*. https://tailwindcss.com/docs/theme/
5. **MDN Web Docs.** *Using media queries for accessibility — Reduced Motion*. https://developer.mozilla.org/en-US/docs/Web/CSS/Guides/Media_queries/Using_for_accessibility

---

**Resumo do direcionamento:** interface pública simples e previsível, três temas opcionais com legibilidade preservada, informações acústicas claras e neutras, gráficos acessíveis e validação da usabilidade com pessoas autistas. A paleta é uma **hipótese de design a testar**, não um padrão clínico.
