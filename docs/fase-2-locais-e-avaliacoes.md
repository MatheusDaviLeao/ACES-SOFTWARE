# Fase 2 — locais, avaliações e moderação

Esta fase introduz a experiência pública do ACES sem transformar medições acústicas em uma nota automática.

## Separação intencional de dados

- **Avaliação comunitária:** uma pessoa autenticada pode manter uma avaliação por local, com nota de 1 a 5 e comentário opcional. Ao enviar novamente, ela atualiza a própria avaliação.
- **Caracterização acústica:** continua ligada a sessões, dispositivos e dashboards técnicos. Não é usada para calcular estrelas nesta fase.
- **Pesquisa futura:** uma associação entre relatos e indicadores pode ser estudada posteriormente com dados suficientes, consentimento e metodologia explícita. A evolução prevista preserva as estrelas e o comentário opcional, acrescentando respostas perceptivas específicas em escala de `Péssimo` a `Excelente`. Ela não deve ser apresentada como diagnóstico nem como certificação de acessibilidade.

## Rotas

| Método | Rota | Acesso | Finalidade |
| --- | --- | --- | --- |
| `GET` | `/api/establishments` | público | Lista locais ordenados por média de avaliações publicadas. |
| `GET` | `/api/establishments/{id}` | público | Exibe um local e somente seus comentários publicados. |
| `PUT` | `/api/establishments/{id}/review` | autenticado | Cria ou atualiza a avaliação da própria conta. |
| `GET` | `/api/moderation/reviews` | `MODERATOR`, `ADMIN` | Fila interna, incluindo avaliações não públicas. |
| `PATCH` | `/api/moderation/reviews/{id}` | `MODERATOR`, `ADMIN` | Altera o estado de moderação. |
| `GET` / `PATCH` | `/api/moderation/users` | `MODERATOR`, `ADMIN` | Consulta e suspensão/reativação de contas. |
| `POST` | `/api/admin/users` | `ADMIN` | Cria contas internas. |
| `POST` | `/api/admin/establishments` | `ADMIN` | Adiciona um local ao catálogo público. |

Os estados são `PUBLISHED`, `HIDDEN` e `REMOVED`. Os dois últimos não aparecem na página pública; a remoção é lógica para preservar rastreabilidade.

## Banco de dados

A migração Flyway `V4__add_place_reviews.sql` acrescenta metadados opcionais aos estabelecimentos e cria `place_reviews`.

- Há uma restrição única em `(establishment_id, author_id)` para evitar repetição de votos pela mesma conta.
- A nota é limitada pelo banco e pela API ao intervalo de 1 a 5.
- Em desenvolvimento, três locais são criados apenas para permitir testar o fluxo. Eles não carregam avaliações sintéticas.

## Interface

- `/` lista os locais e distingue a ausência de avaliações de uma nota baixa.
- `/locais/{id}` exibe comentários publicados e permite que uma pessoa logada publique ou atualize seu relato.
- `/moderacao` é interna e permite publicar, ocultar ou remover logicamente comentários.

## Papéis internos

- `ANALYST`: acessa somente os dashboards e APIs de caracterização sonora.
- `MODERATOR`: visualiza e modera comentários/avaliações e pode suspender contas de usuários comuns.
- `ADMIN`: acumula as permissões de analista e moderador; também cria contas internas de `MODERATOR`, `ANALYST` e `ADMIN` em `/admin`.

O painel em `/dashboard` é restrito a `ANALYST` ou `ADMIN`. As rotas de moderação não são acessíveis ao analista.

Suspender uma conta é reversível e invalida seus JWTs em chamadas posteriores à API.

## Próxima evolução das avaliações

A implementação atual registra somente estrela e comentário opcional. Em fase posterior, o mesmo envio de avaliação poderá registrar dimensões acústicas percebidas, cada uma na escala `Péssimo`, `Ruim`, `Normal`, `Bom` e `Excelente`:

- intensidade sonora percebida;
- frequência de ruídos inesperados;
- presença de sons repetitivos;
- dificuldade para conversar devido ao ruído de fundo.

O desenho detalhado, incluindo a necessidade de consentimento e o vínculo por local/período com sessões acústicas, está em `docs/modelo-de-indicadores.md`. Não há campos, endpoints ou inferências automáticas implementados para essas dimensões nesta fase.
