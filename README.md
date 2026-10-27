# ACES-SOFTWARE

Monorepo do ACES: portal React em `apps/web`, contratos TypeScript em `packages/shared` e API Spring Boot em `backend`.

## Pré-requisitos

- Node.js 22+ e npm
- Java 21
- Docker e Docker Compose

## Desenvolvimento local

```bash
docker compose up -d
npm install
npm run dev:web
cd backend && ./mvnw spring-boot:run
```

O Vite encaminha `/api` ao backend local. O PostgreSQL é publicado na porta local `5433` para não conflitar com instalações locais. O endpoint inicial é `GET /api/health`. O perfil `dev` usa PostgreSQL; o perfil `test` usa H2 em memória. `ddl-auto=update` é exclusivo do desenvolvimento.
