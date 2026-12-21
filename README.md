# LIFELAB

**Explore. Learn. Create. Share.**
A personal life companion and creative community: write, read, create, explore, grow and connect.

| Layer | Stack |
|---|---|
| Frontend | Next.js 16 (App Router), React 19, TypeScript (strict), Tailwind CSS 4, shadcn/ui, TanStack Query, React Hook Form + Zod |
| Backend | Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA, Flyway, springdoc OpenAPI |
| Database | PostgreSQL 16 |
| Tooling | Maven Wrapper, Docker Compose, Vitest, Playwright, JUnit 5 + Testcontainers, ArchUnit |

> **Status:** Foundation, authentication, profile and uploads, the **Write**, **Read**, **Create**, **Explore**, **Grow** and **My Life Journey** modules **Connect**, global search and statistics, the **Idea Box** and **challenges** are done (see [docs/roadmap.md](docs/roadmap.md)). The **optional AI assistant** is built and off by default (see [docs/assistant.md](docs/assistant.md)). Quality and deployment work is done too: [security](docs/security.md), [accessibility](docs/accessibility.md), [performance](docs/performance.md) and [deployment](docs/deployment.md), each with what was and was not verified. To see it lived in, [docs/demo-data.md](docs/demo-data.md) explains how to fill a local copy with a fictional Tunisian community.
> See [docs/architecture.md](docs/architecture.md), [docs/auth.md](docs/auth.md), [docs/database.md](docs/database.md) and [docs/roadmap.md](docs/roadmap.md).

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
Sign up at http://localhost:3000/register; the confirmation e-mail appears in Mailpit at http://localhost:8025.

### Configuration

Defaults work out of the box for development. To override, copy `.env.example` to `.env`.

| Variable | Used by | Default |
|---|---|---|
| `POSTGRES_DB/USER/PASSWORD/PORT` | docker compose | `lifelab` / `lifelab` / `lifelab_dev` / `5432` |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | backend | local compose database (**required, no defaults, in `prod`**) |
| `CORS_ALLOWED_ORIGINS` | backend | `http://localhost:3000` |
| `SPRING_PROFILES_ACTIVE` | backend | `dev` (`test` for tests, `prod` in the Docker image) |
| `JWT_SECRET` | backend | dev-only default in `dev`/`test`; **required (>= 32 chars) in `prod`** |
| `COOKIE_SECURE` | backend | `false` in `dev`, `true` otherwise |
| `FRONTEND_URL` | backend | `http://localhost:3000` (used in e-mail links) |
| `MAIL_HOST/PORT/USERNAME/PASSWORD` | backend | Mailpit on `localhost:1025` |
| `STORAGE_TYPE` | backend | `local` (`s3` in `prod`) |
| `STORAGE_LOCAL_DIR` | backend | `./uploads` (git-ignored) |
| `S3_BUCKET/REGION/ENDPOINT/ACCESS_KEY/SECRET_KEY/PATH_STYLE` | backend | required when `STORAGE_TYPE=s3`; no defaults for the keys |
| `RATE_LIMIT_ENABLED` | backend | `true` |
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
cd frontend && npx playwright test  # e2e without a backend: public pages only

# Full auth e2e (real backend + Mailpit). Start the stack first:
#   docker compose up -d db mailpit
#   RATE_LIMIT_ENABLED=false ./mvnw spring-boot:run        (in backend/)
#   npm run build && npm run start                          (in frontend/)
E2E_BACKEND=1 npx playwright test
cd frontend && npm run lint && npm run typecheck
```

## Project layout

```
backend/    Spring Boot modular monolith (com.lifelab.{config,security,common,auth,user,write,read,create,explore,grow,connect,inspire,assistant,journey,notification,search,stats,storage})
frontend/   Next.js app (src/app routes, src/components, src/lib/api centralized API client)
docs/       architecture, auth, database, storage, module guides, security, accessibility, performance, deployment, roadmap
docker-compose.yml        local PostgreSQL, Mailpit and backend
docker-compose.prod.yml   production stack (Caddy, frontend, backend, PostgreSQL); see docs/deployment.md
deploy/                   Caddyfile and smoke test; .github/workflows/ci.yml is the CI pipeline (not yet run)
```

## Deployment

One server with Docker: `cp .env.production.example .env.production`, fill it in, then
`docker compose -f docker-compose.prod.yml --env-file .env.production up -d --build` and `deploy/smoke.sh https://your.domain`.
Configuration, backups, upgrades, the first administrator and the limits (single backend instance, in-memory rate limiter)
are in [docs/deployment.md](docs/deployment.md).
