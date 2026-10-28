# ACES-SOFTWARE

Monorepo do ACES: portal React em `apps/web`, contratos TypeScript em `packages/shared` e API Spring Boot em `backend`. O projeto caracteriza quantitativamente ambientes acústicos e, futuramente, poderá relacionar essas medições a avaliações perceptivas voluntárias; não certifica acessibilidade nem produz diagnóstico clínico.

## Pré-requisitos

- Node.js 22+ e npm
- Java 21
- Docker e Docker Compose

## Subir tudo com Docker

```bash
docker compose up --build
```

Abra http://localhost:5173/dashboard. Esse comando inicia PostgreSQL, backend Spring Boot e portal web. Para encerrar, use `Ctrl+C`; para executar em segundo plano, use `docker compose up --build -d`.

## Desenvolvimento local sem containers para web/backend

```bash
docker compose up -d
npm install
npm run dev:web
cd backend && ./mvnw spring-boot:run
```

O Vite encaminha `/api` ao backend local. O PostgreSQL é publicado na porta local `5433` para não conflitar com instalações locais. O endpoint inicial é `GET /api/health`. Os perfis `dev` e `test` usam Flyway para criar e evoluir o esquema; o Hibernate opera com `ddl-auto=validate`, portanto não altera tabelas automaticamente.

## Acesso local

O portal possui cadastro e login. Em `dev`, o backend cria um analista local para consultar o painel técnico:

- e-mail: `analyst@aces.local`
- senha: `aces-dev-only`

Esses valores servem somente ao Docker/local. Antes de qualquer implantação, defina `JWT_SECRET`, `DEV_ADMIN_EMAIL` e `DEV_ADMIN_PASSWORD` no ambiente, com valores secretos próprios. Usuários cadastrados pela interface recebem o papel `USER` e não acessam os dashboards técnicos.

## Fase 2: locais e avaliações

O aplicativo público lista locais em `/` e permite avaliações voluntárias por estrelas e comentários em `/locais/{id}`. A modelagem, as rotas e a separação entre relato humano e medição técnica estão em [docs/fase-2-locais-e-avaliacoes.md](docs/fase-2-locais-e-avaliacoes.md).
