Eu **não utilizaria branco puro (`#FFFFFF`) como fundo principal do ACES 2**. Para um aplicativo direcionado também a pessoas autistas, considero mais interessante utilizar um fundo levemente azulado ou acinzentado, com baixa saturação.

Isso não significa que o branco seja comprovadamente prejudicial para pessoas autistas. A pesquisa do projeto AASPIRE indica que existem preferências muito diferentes em relação a cores e contrastes, recomendando disponibilizar alternativas claras, escuras e neutras. ([pmc.ncbi.nlm.nih.gov](https://pmc.ncbi.nlm.nih.gov/articles/PMC6485264/?utm_source=chatgpt.com))

Minha proposta é manter a identidade **Azul Sereno**, mas diferenciar cuidadosamente as cores de cada elemento da interface.

# 1. Paleta principal — Azul Sereno

**Tema padrão: claro, suave e levemente azulado.**

A intenção é criar uma interface profissional, com elementos facilmente distinguíveis, sem recorrer a cores muito saturadas.

## A. Estrutura e fundos

| Elemento | Cor | HEX | Utilização |
|---|---|---|---|
| Fundo principal | Cinza azulado muito claro | `#F2F5F7` | Fundo geral das páginas |
| Fundo dos cards | Branco suavizado | `#FBFCFD` | Estabelecimentos, métricas e gráficos |
| Fundo secundário | Azul acinzentado | `#EAF1F4` | Painéis e seções secundárias |
| Cabeçalho | Azul muito claro | `#E7EFF3` | Navbar e menu superior |
| Bordas decorativas | Cinza azulado | `#CEDBE2` | Separação visual de cards |
| Bordas de inputs | Cinza azulado escuro | `#637C8B` | Campos de formulário |

### Minha justificativa

Eu utilizaria o contraste entre o fundo geral e os cards para estabelecer a hierarquia visual.

Por exemplo:

- A página inteira apresenta `#F2F5F7`.
- Cada estabelecimento aparece em um card `#FBFCFD`.
- Um painel de informações complementares utiliza `#EAF1F4`.

Essa combinação permite distinguir visualmente as áreas sem precisar de sombras fortes.

O W3C recomenda separar informações em regiões claras e organizadas, utilizando espaçamento, bordas e fundos simples para facilitar a compreensão. ([w3.org](https://www.w3.org/TR/coga-usable/?trk=public_post_comment-text&utm_source=chatgpt.com))

---

## B. Botões e elementos interativos

Aqui eu utilizaria um azul mais forte, porque os botões precisam ser facilmente identificáveis.

| Elemento | Cor | HEX |
|---|---|---|
| Botão primário | Azul-petróleo | `#245B73` |
| Texto do botão primário | Branco | `#FFFFFF` |
| Botão primário em hover | Azul-petróleo escuro | `#17465A` |
| Botão secundário | Azul acinzentado claro | `#DDE9EF` |
| Texto do botão secundário | Azul escuro | `#234E63` |
| Links | Azul-petróleo | `#245B73` |
| Elemento selecionado | Azul claro | `#D9EAF1` |
| Indicador de foco | Azul-petróleo | `#245B73` |

**Uma decisão importante:** botões primários devem ter a mesma aparência em todo o aplicativo.

Por exemplo, o botão "Ver estabelecimento" deve utilizar a mesma cor, formato e comportamento em qualquer página.

Eu evitaria botões com gradientes, efeitos de brilho ou animações excessivas.

---

## C. Textos

Não recomendo utilizar preto puro (`#000000`) em toda a interface.

O azul-acinzentado escuro combina melhor com a identidade visual e ainda proporciona excelente legibilidade.

| Elemento | HEX | Utilização |
|---|---|---|
| Texto principal | `#1B303B` | Parágrafos e informações importantes |
| Títulos | `#1B303B` | Títulos e subtítulos |
| Texto secundário | `#526775` | Descrições, datas e informações complementares |
| Texto em botões primários | `#FFFFFF` | Botões azuis |
| Texto de links | `#245B73` | Elementos clicáveis |

Calculei o contraste das principais combinações:

| Combinação | Contraste |
|---|---:|
| Texto principal / fundo geral | 12,51:1 |
| Texto principal / card | 13,34:1 |
| Texto secundário / card | 5,75:1 |
| Texto branco / botão primário | 7,45:1 |

Todas essas combinações superam o requisito WCAG AA de 4,5:1 para textos comuns. ([w3.org](https://www.w3.org/TR/WCAG22/?cq_net=g&utm_source=chatgpt.com))

É possível manter o contraste necessário à leitura sem utilizar branco puro como fundo principal.

---

# 2. Cores para os dashboards acústicos

Aqui precisamos tomar um cuidado especial.

O ACES apresenta informações como intensidade sonora, variações temporais, FFT e eventos abruptos.

Minha recomendação é **utilizar poucas cores diferentes em cada gráfico**, evitando espectros permanentemente coloridos como os presentes no logotipo.

### Cores das séries

| Indicador | Cor | HEX |
|---|---|---|
| RMS / intensidade | Azul-petróleo | `#276B85` |
| Amplitude de pico | Laranja-terroso | `#9B5A23` |
| Variação temporal | Roxo suave escuro | `#6E559B` |
| Distribuição espectral | Verde-petróleo | `#2F786A` |
| Fundo dos gráficos | Branco suavizado | `#FBFCFD` |

A escolha dessas cores é uma proposta de organização visual, não uma associação científica entre determinada cor e determinada frequência sonora.

### Como eu organizaria os gráficos

**Gráfico RMS**

Uma única linha azul, com fundo claro e grade discreta.

**Gráfico de picos**

Linha laranja-terroso para diferenciar os valores de pico dos valores RMS.

**Gráfico FFT**

Barras ou linha verde-petróleo, sem um arco-íris de frequências.

**Eventos abruptos**

Marcadores específicos, acompanhados de identificação textual e informações sobre o evento.

A cor nunca deve ser o único meio de distinguir informações. Essa é uma exigência da WCAG. ([w3.org](https://www.w3.org/TR/WCAG22/?cq_net=g&utm_source=chatgpt.com))

Também evitaria que os gráficos fiquem se movimentando continuamente sem possibilidade de pausa.

---

# 3. Avisos, erros e estados do sistema

Essas cores precisam existir, mas eu utilizaria versões menos saturadas de vermelho, amarelo e verde.

| Estado | Fundo | Texto |
|---|---|---|
| Sucesso | `#E3F2EB` | `#216247` |
| Aviso | `#FFF1D9` | `#7F4A10` |
| Erro | `#FCE8E6` | `#992F35` |
| Dados indisponíveis | `#E8EDF1` | `#435766` |

Por exemplo, quando uma sessão não possui dados, o aplicativo não deve simplesmente mostrar um aviso vermelho.

Eu utilizaria um painel neutro contendo:

**Medição indisponível**

Não existem dados acústicos disponíveis para este estabelecimento no período selecionado.

Isso é mais claro do que associar qualquer ausência de informação a um erro.

O uso das cores deve reforçar o significado da mensagem, não substituí-la.

---

# 4. Tema escuro

Eu implementaria um modo escuro opcional, mantendo a mesma organização visual.

Em vez de usar preto puro, escolheria um azul-marinho acinzentado.

| Elemento | Tema claro | Tema escuro |
|---|---|---|
| Fundo principal | `#F2F5F7` | `#111B25` |
| Cards | `#FBFCFD` | `#1D2B36` |
| Fundo secundário | `#EAF1F4` | `#243644` |
| Texto principal | `#1B303B` | `#EFF4F6` |
| Texto secundário | `#526775` | `#C0CFD6` |
| Botão primário | `#245B73` | `#91D2E5` |
| Texto do botão primário | `#FFFFFF` | `#10222D` |
| Botão secundário | `#DDE9EF` | `#304756` |

O tema escuro também deve evitar contrastes excessivamente luminosos em grandes áreas.

**Importante:** o modo escuro não deve ser considerado necessariamente melhor para pessoas autistas. A escolha precisa permanecer com o usuário.

---

# 5. Terceira opção: tema suave

Além do tema claro e do escuro, eu disponibilizaria um modo com tonalidades mais neutras.

AASPIRE recomenda explicitamente oferecer uma opção de paleta neutra com menor contraste visual geral para pessoas com sensibilidade visual, sem abandonar alternativas de maior contraste. ([journals.sagepub.com](https://journals.sagepub.com/doi/full/10.1089/aut.2018.0020?utm_source=chatgpt.com))

| Elemento | HEX |
|---|---|
| Fundo principal | `#EEF3F1` |
| Cards | `#F7FAF8` |
| Texto principal | `#253F42` |
| Texto secundário | `#53676A` |
| Botão primário | `#315E6B` |
| Texto dos botões | `#FFFFFF` |
| Bordas | `#C7D6D2` |

Essa paleta possui um leve tom esverdeado, com aspecto mais neutro.

Ela pode ser oferecida como opção, sem presumir que será a preferida de todos.

---

# 6. Como implementar no React + Tailwind CSS

Eu organizaria as cores em variáveis semânticas, facilitando a criação dos três temas.

Para o tema padrão:

```css
:root {
  /* Estrutura */
  --background: #F2F5F7;
  --surface: #FBFCFD;
  --surface-secondary: #EAF1F4;
  --header: #E7EFF3;
  --border: #CEDBE2;
  --input-border: #637C8B;

  /* Textos */
  --text-primary: #1B303B;
  --text-secondary: #526775;

  /* Botões */
  --primary: #245B73;
  --primary-hover: #17465A;
  --primary-foreground: #FFFFFF;

  --secondary: #DDE9EF;
  --secondary-foreground: #234E63;

  /* Interatividade */
  --selected: #D9EAF1;
  --focus-ring: #245B73;

  /* Gráficos */
  --chart-rms: #276B85;
  --chart-peak: #9B5A23;
  --chart-variation: #6E559B;
  --chart-spectrum: #2F786A;

  /* Estados */
  --success-bg: #E3F2EB;
  --success-text: #216247;

  --warning-bg: #FFF1D9;
  --warning-text: #7F4A10;

  --error-bg: #FCE8E6;
  --error-text: #992F35;
}
```

Assim, os componentes do React não precisam conhecer códigos de cores específicos.

Um componente `Button` utiliza `--primary`, enquanto um componente `AcousticChart` utiliza as variáveis relacionadas aos gráficos.

Isso facilita manter o design consistente e trocar o tema sem alterar as funcionalidades.

---

# 7. Minha proposta definitiva para o ACES 2

Eu utilizaria a seguinte distribuição de cores na interface:

| Região da aplicação | Cor |
|---|---|
| **Fundo geral** | `#F2F5F7` |
| **Barra superior** | `#E7EFF3` |
| **Cards de estabelecimentos** | `#FBFCFD` |
| **Cards de métricas acústicas** | `#FBFCFD` |
| **Botões principais** | `#245B73` |
| **Botões secundários** | `#DDE9EF` |
| **Títulos e textos** | `#1B303B` |
| **Descrições** | `#526775` |
| **Fundo dos gráficos** | `#FBFCFD` |
| **Bordas** | `#CEDBE2` |

Essa seria minha escolha inicial para o portal público e para o dashboard do gestor.

### Uma consideração importante

Não acredito que a identidade visual do ACES deva se resumir a utilizar cores suaves.

A organização das informações, a previsibilidade da navegação e a capacidade de personalização provavelmente terão um impacto mais importante na usabilidade do que pequenas diferenças entre tonalidades de azul.

As recomendações do W3C enfatizam justamente a consistência visual, a organização das informações e a redução de elementos distrativos. ([w3.org](https://www.w3.org/TR/coga-usable/?utm_source=chatgpt.com))

**Minha recomendação é utilizar o fundo `#F2F5F7` como padrão, cards `#FBFCFD` e azul-petróleo `#245B73` para as ações principais.** É uma combinação sóbria, com contrastes de texto verificados, adequada para iniciar os testes de usabilidade.

Eu também adotaria os três temas — **Claro, Suave e Escuro** — desde que a escolha fique salva nas preferências do usuário.

A paleta é uma hipótese inicial de design: a validação de conforto visual e facilidade de uso ainda deve ser feita com participantes autistas.
