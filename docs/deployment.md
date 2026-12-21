# Deployment

How to run LIFELAB for real people on one server with Docker, how to operate it, and what has and has not been verified.

```
internet ──▶ proxy (Caddy, TLS, :80/:443) ──▶ frontend (Next.js, :3000) ──/api/v1/*──▶ backend (Spring Boot, :8080) ──▶ db (PostgreSQL)
                                                                                         └──▶ uploads volume (or an S3 bucket)
```

Only the proxy is reachable from outside. The frontend serves the pages and forwards `/api/v1/*` to the backend, so the
browser only ever talks to one origin and the session cookies stay first-party. The database and the backend publish no ports.

## What you need

- A Linux server with Docker and the Compose plugin, a domain name pointing at it, and ports 80 and 443 open.
- An SMTP account (verification and password-reset e-mails are part of sign-up: without it nobody can create an account).
- Optionally an S3-compatible bucket for uploads (otherwise they live in a Docker volume on that server), and an API key
  for the assistant (off by default).

## First deployment

```bash
git clone <your repository> lifelab && cd lifelab
cp .env.production.example .env.production      # fill it in; it is git-ignored
docker compose -f docker-compose.prod.yml --env-file .env.production up -d --build
deploy/smoke.sh https://your.domain
```

Every required value is written `${VAR:?message}` in `docker-compose.prod.yml`, so a missing secret stops the start with a
message instead of falling back to a default. In the `prod` profile the backend additionally refuses to start without a
`JWT_SECRET` of at least 32 characters, uses secure cookies, disables the API documentation and has no default for
the database credentials.

Database migrations (Flyway) run automatically when the backend starts.

### Configuration

| Variable | Required | Meaning |
|---|---|---|
| `PUBLIC_URL` | yes | The address people use, without a trailing slash. Used for CORS and for links in e-mails |
| `SITE_ADDRESS` | yes | Your domain (HTTPS certificates are obtained and renewed by Caddy), or `:80` if another proxy terminates TLS |
| `POSTGRES_PASSWORD` | yes | Database password |
| `JWT_SECRET` | yes | At least 32 random characters. Changing it signs everybody out |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | `MAIL_HOST` yes | SMTP (default port 587 with STARTTLS and authentication) |
| `STORAGE_TYPE` | no | `local` (default, a volume) or `s3` with `S3_BUCKET`, `S3_REGION`, `S3_ENDPOINT`, `S3_ACCESS_KEY`, `S3_SECRET_KEY` |
| `ASSISTANT_*` | no | Optional AI assistant. Read [assistant.md](assistant.md) before enabling it for other people |
| `HTTP_PORT`, `HTTPS_PORT` | no | Host ports of the proxy (80 and 443) |

Other backend settings (rate limits, assistant limits, token lifetimes) are in `backend/src/main/resources/application.yml`
and can be overridden with environment variables.

### The first administrator

There is no sign-up path to administrator. Create an account normally, then grant the role in the database (the only thing
administrators can do today is review reports, see [connect.md](connect.md)):

```bash
docker compose -f docker-compose.prod.yml exec db psql -U lifelab -d lifelab -c \
  "insert into user_roles (user_id, role_id) select id, 2 from users where email = 'you@example.com'"
```

## Operating it

**Health.** `GET /actuator/health/readiness` and `/liveness` on the backend (used by the container health checks; not
reachable from outside). `docker compose -f docker-compose.prod.yml ps` shows each service's health.

**Logs.** `docker compose -f docker-compose.prod.yml logs -f backend`. Logs contain no e-mail addresses, tokens or user
text (reviewed in [security.md](security.md)).

**Backups.** Two things hold data. Back up both, and **try a restore** at least once:

```bash
# database
docker compose -f docker-compose.prod.yml exec -T db pg_dump -U lifelab -Fc lifelab > lifelab-$(date +%F).dump
# uploads (only with STORAGE_TYPE=local; with s3, use your provider's versioning or replication)
docker run --rm -v lifelab-prod_uploads:/data -v "$PWD":/backup alpine tar czf /backup/uploads-$(date +%F).tgz -C /data .
# restore the database into an empty one
docker compose -f docker-compose.prod.yml exec -T db pg_restore -U lifelab -d lifelab --clean --if-exists < lifelab-YYYY-MM-DD.dump
```

**Upgrading.** Back up, then `git pull && docker compose -f docker-compose.prod.yml --env-file .env.production up -d --build`.
Migrations are forward-only: there is no automatic rollback, so a downgrade means restoring the backup taken before the
upgrade. The backend is unavailable for the 30 to 60 seconds it takes to restart.

**Certificates.** Caddy renews them itself and keeps them in the `caddy-data` volume; keep that volume.

**Secrets.** Rotate `JWT_SECRET` to sign everybody out (for example after a suspected leak). Rotating the assistant key only
needs a restart of the backend. Never put either in the repository or in an image.

## Limits you should know about

1. **One backend instance.** The rate limiter keeps its counters in memory, per instance, and they reset on restart.
   Running several backends behind a balancer multiplies every limit and needs a shared store (for example Redis), which
   is not built. Uploads with `STORAGE_TYPE=local` are also tied to one server; use `s3` before adding servers.
2. **The client address is read from `X-Forwarded-For`.** Rate limiting is per client address. In production the backend
   trusts that header (`server.forward-headers-strategy=native`, which only accepts it from private network ranges, as
   Docker networks are). That is only correct if the backend can **only** be reached through the proxy, so never publish
   its port and never add a route that bypasses the proxy.
3. **No automated off-site backups, monitoring or alerting** are included. Add your host's tools.
4. **Updates to the base images** (PostgreSQL, Caddy, Java, Node) are yours to rebuild and apply.

## Continuous integration

`.github/workflows/ci.yml` runs the backend build and tests, the frontend lint, type check, unit tests, build and
`npm audit`, and builds both images. **It has not been run**: there was no runner to try it on. The end-to-end browser suite
(Playwright) is deliberately not in it, because it needs the backend, PostgreSQL and a mail catcher running; to run it
locally:

```bash
docker compose up -d db mailpit
(cd backend && RATE_LIMIT_ENABLED=false ./mvnw spring-boot:run)           # in another terminal
(cd frontend && E2E_BACKEND=1 npx playwright test --workers=1)
```

The assistant tests that need it also use `e2e/support/assistant-stub.mjs` with `E2E_ASSISTANT=1` (see [assistant.md](assistant.md)).

## What was verified


Built and run locally on 2026-12-21 with `docker-compose.prod.yml` and throwaway secrets (domain `localhost`, Caddy's own
local certificate, ports 8088 and 8443, no real SMTP server), then `deploy/smoke.sh --insecure --verify-with` passed 18 of 18 checks:

- All four services reach *healthy* (database, backend, frontend, proxy up).
- The home page, security headers (CSP, `X-Frame-Options`, HSTS over HTTPS, no `X-Powered-By`) and the API through the proxy work.
- Private endpoints answer 401 as `problem+json` without a stack trace; actuator, Swagger UI and the OpenAPI document are not reachable from outside.
- A new account can register even though the e-mail cannot be sent (the failure is logged without the address and does not break sign-up), can sign in once verified, gets an `HttpOnly` and `Secure` cookie, can read its profile, and a write without the CSRF header is refused with 403.
- The stack was then removed with its volumes.

Two defects were found and fixed by that run: the backend image build failed when Maven's downloads failed inside the build
container (it now retries), and the frontend health check failed because `localhost` resolves to IPv6 in Alpine while the server listens on IPv4.

**Not verified:** a real domain with a certificate issued by Let's Encrypt; sending real e-mail (so the verification link was
bypassed by setting `email_verified` in the database); the S3 storage adapter against a real bucket; the assistant in production;
that the real client address, not the proxy's, reaches the rate limiter through Caddy and Next.js (it is designed to, see limit 2,
but not checked); backup restore; upgrade from one version to the next; behaviour under load or with several servers.
