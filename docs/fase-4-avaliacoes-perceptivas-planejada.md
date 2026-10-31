# Fase 4 — avaliações perceptivas e análise exploratória

## Objetivo entregue

A Fase 4 adiciona a **Camada 2 — avaliações perceptivas** ao fluxo de estrelas e comentários. Ela registra relatos voluntários sobre o ambiente sonoro sem usar o dashboard acústico para calcular uma nota, diagnóstico, certificação ou recomendação automática.

## Formulário público

Uma pessoa autenticada pode enviar ou atualizar, para cada local:

1. nota geral de 1 a 5 estrelas;
2. comentário opcional;
3. opcionalmente, o questionário completo de quatro dimensões;
4. data aproximada da visita, opcional;
5. consentimento separado para uso anonimizado em análise exploratória.

As quatro dimensões usam a escala `Péssimo`, `Ruim`, `Normal`, `Bom` e `Excelente`. Todas têm redação positiva:

- conforto em relação à intensidade sonora;
- previsibilidade dos sons;
- conforto em relação a sons repetitivos;
- facilidade para conversar apesar do ruído de fundo.

O questionário é opcional como bloco. Quando a pessoa opta por respondê-lo, as quatro respostas são obrigatórias. Ao editar, ela pode remover todo o questionário ou retirar o consentimento, sem impedir que estrelas e comentário permaneçam publicados.

## Privacidade e publicação

- Respostas individuais não aparecem na lista pública de comentários nem na fila de moderação.
- O consentimento começa desmarcado e não condiciona a publicação da avaliação.
- Somente respostas completas, consentidas e publicadas alimentam a visão de pesquisa interna.
- Resumos públicos e internos exibem médias somente a partir de cinco respostas elegíveis.
- As interfaces e APIs de análise não expõem autor, e-mail ou respostas individuais.

Ainda é necessário definir política institucional de retenção, base legal, termo de consentimento e aprovação ética antes de usar os dados fora do contexto de demonstração/desenvolvimento.

## Banco de dados

A migração Flyway `V9__add_perceptual_review_assessments.sql` cria `place_review_perceptions`, uma relação de no máximo uma resposta por avaliação.

- As quatro notas têm restrição entre 1 e 5.
- `questionnaire_version` registra a versão `v1` das perguntas.
- `research_consent_at` existe somente enquanto o consentimento estiver ativo.
- `visit_date` é opcional e não pode estar no futuro pela validação da API.
- Remover o questionário remove também os dados perceptivos e o consentimento associados à avaliação.

## Rotas

| Método | Rota | Acesso | Finalidade |
| --- | --- | --- | --- |
| `PUT` | `/api/establishments/{id}/review` | pessoa autenticada | Cria/atualiza estrela, comentário e questionário. |
| `GET` | `/api/establishments/{id}/my-review` | pessoa autenticada | Recupera a própria avaliação para edição. |
| `GET` | `/api/establishments/{id}` | público | Inclui apenas resumo agregado seguro, além das avaliações publicadas. |
| `GET` | `/api/internal/establishments/{id}/perceptual-analysis` | `ANALYST`, `ADMIN` | Consulta agregada de respostas consentidas e quantidade de sessões acústicas no período. |

O endpoint interno aceita `from` e `to` em ISO-8601. O intervalo filtra respostas pela última atualização da avaliação e sessões pelo início da sessão. Portanto, ele oferece contexto temporal, não um vínculo individual entre uma pessoa e uma medição.

## Interface

- `/locais/{id}`: formulário com questionário opcional e resumo comunitário seguro.
- `/dashboard/locais/{id}/percepcoes`: consulta interna de respostas consentidas, filtro de período e contagem de sessões acústicas registradas.

O painel interno diz explicitamente que a comparação é exploratória. Uma coincidência temporal entre respostas e sessões não demonstra causalidade; também não há aprendizado de máquina nesta fase.

## Fora do escopo

- calcular estrelas a partir do PCM ou do dashboard;
- expor resposta perceptiva individual ao público, moderadores ou analistas;
- inferir condição de saúde, sensibilidade auditiva ou adequação de um local;
- modelo de aprendizado de máquina, recomendação automática ou classificação de conforto;
- coleta de dados pessoais sensíveis e estudo com pessoas sem a governança ética apropriada.
