# Fase 1 — autenticação e acesso técnico

## Entregue

- Migração Flyway V3 para `app_users`.
- Cadastro, login e consulta de sessão em `/api/auth`.
- Senhas armazenadas exclusivamente com BCrypt.
- JWT HMAC-SHA256 de duração configurável.
- Papéis `USER`, `MODERATOR`, `ANALYST` e `ADMIN`.
- Dashboard e ingestão em rotas técnicas protegidas para `ANALYST` ou `ADMIN`.
- Conta local de analista criada apenas no perfil `dev`.
- Guarda de rota, login, cadastro e encerramento de sessão no portal web.

## Contrato de acesso

| Rota | Acesso |
| --- | --- |
| `GET /api/health` | público |
| `POST /api/auth/register` | público |
| `POST /api/auth/login` | público |
| `GET /api/auth/me` | token válido |
| `GET /api/internal/sessions/{id}/measurements` | `ANALYST` ou `ADMIN` |
| `POST /api/dev/demo/sessions` | perfil Spring `dev` e `ANALYST` ou `ADMIN` |
| `/api/ingestion/**` | `ANALYST` ou `ADMIN` nesta fase; autenticação de dispositivos será uma evolução própria |

O papel de analista não deve ser confundido com ser desenvolvedor. Em produção, atribuir ou revogar papéis será uma ação administrativa; a futura moderação de comentários utilizará `MODERATOR` ou `ADMIN` e manterá trilha de auditoria.

## Configuração

`JWT_SECRET` deve possuir ao menos 32 bytes. O valor padrão existe exclusivamente para o perfil local `dev`; não é aceitável em produção. `JWT_EXPIRATION` aceita duração ISO-8601, como `PT8H`.
