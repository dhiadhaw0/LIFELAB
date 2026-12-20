# LIFELAB

**Explore. Learn. Create. Share.**
A personal life companion and creative community: write, read, create, explore, grow and connect.

| Layer | Stack |
|---|---|
| Frontend | Next.js 16 (App Router), React 19, TypeScript (strict), Tailwind CSS 4, shadcn/ui, TanStack Query, React Hook Form + Zod |
| Backend | Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA, Flyway, springdoc OpenAPI |
| Database | PostgreSQL 16 |
| Tooling | Maven Wrapper, Docker Compose, Vitest, Playwright, JUnit 5 + Testcontainers, ArchUnit |

> **Status:** Phase 1a (foundation) is done. Authentication is Phase 1b; the product modules follow.
> See [docs/architecture.md](docs/architecture.md) for decisions and [docs/roadmap.md](docs/roadmap.md) for progress.

## Prerequisites

- JDK 21, Node.js 20+ (developed on 24), Docker Desktop (PostgreSQL and the Testcontainers tests need it)
- Maven is **not** required: use the wrapper (`backend/mvnw`).

## Run locally

```bash
# 1. Infrastructure: PostgreSQL 16 + Mailpit (dev mail catcher, UI on http://localhost:8025)
docker compose up -d db mailpit

# 2. Backend (profile "dev" is the default). Flyway migrates the schema on startup.
cd backend
./mvnw spring-boot:run          # http://localhost:8080  |  Swagger UI: /swagger-ui.html

# 3. Frontend
cd frontend
npm install
npm run dev                     # http://localhost:3000  (proxies /api/v1/* to the backend)
```

Everything in containers instead: `docker compose up --build` (backend only; run the frontend with `npm run dev`).

### Configuration

Defaults work out of the box for development. To override, copy `.env.example` to `.env`.

| Variable | Used by | Default |
|---|---|---|
| `POSTGRES_DB/USER/PASSWORD/PORT` | docker compose | `lifelab` / `lifelab` / `lifelab_dev` / `5432` |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | backend | local compose database (**required, no defaults, in `prod`**) |
| `CORS_ALLOWED_ORIGINS` | backend | `http://localhost:3000` |
| `SPRING_PROFILES_ACTIVE` | backend | `dev` (`test` for tests, `prod` in the Docker image) |
| `API_DOCS_ENABLED` | backend (prod) | `false` |
| `BACKEND_URL` | frontend (server side) | `http://localhost:8080` |

Secrets never live in the repository. Production values come from the environment only.

### Database migrations

Flyway runs automatically when the backend starts; scripts are in `backend/src/main/resources/db/migration`
(`V<n>__<description>.sql`). Hibernate is set to `ddl-auto: validate`, so the schema can only change through a
migration. Never edit an applied migration; add a new one.

## Tests

```bash
cd backend  && ./mvnw test          # unit + integration (Testcontainers starts its own PostgreSQL; Docker must be running)
cd frontend && npm test             # Vitest + React Testing Library
cd frontend && npx playwright install chromium   # once
cd frontend && npx playwright test  # e2e (builds and starts the app; set E2E_BACKEND=1 with the backend up for proxy tests)
cd frontend && npm run lint && npm run typecheck
```

## Project layout

```
backend/    Spring Boot modular monolith (com.lifelab.{config,security,common,auth,user,write,read,create,explore,grow,connect,journey,notification,storage})
frontend/   Next.js app (src/app routes, src/components, src/lib/api centralized API client)
docs/       architecture and roadmap
docker-compose.yml   local PostgreSQL, Mailpit and backend
```

## Deployment

Documented fully in Phase 5. Summary of the intended shape: frontend on Vercel (or any Node host) with `BACKEND_URL`
pointing at the API; backend as the Docker image built from `backend/Dockerfile` on a Java-friendly host, with managed
PostgreSQL, `SPRING_PROFILES_ACTIVE=prod` and the variables above.
