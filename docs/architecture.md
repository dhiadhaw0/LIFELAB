# LIFELAB architecture (living document)

## Shape

Monorepo: `backend/` (Spring Boot modular monolith), `frontend/` (Next.js), PostgreSQL. No microservices.

## Backend

- Packages under `com.lifelab`, one per module; each module owns `controller / service / repository / dto / entity / mapper`.
- **Boundaries are enforced** by `ModuleBoundaryTest` (ArchUnit): `common` depends on no feature module; controllers never touch repositories or entities; DTOs never reference entities.
- Cross-module effects (e.g. a published post producing a timeline event) go through Spring application events, not through another module's repositories.
- **Errors:** every failure is an RFC 9457 problem body with `code`, `timestamp` and, for validation, `errors[]`. Unexpected exceptions never leak internals. A caller asking for someone else's private resource gets **404**, not 403, so existence is not revealed.
- **IDs:** application-generated UUIDv7 (`UuidV7`), so primary-key indexes stay append-mostly.
- **Schema:** Flyway only; Hibernate `ddl-auto: validate`. `V1` provides `citext` and a `set_updated_at()` trigger function.
- **Docs:** OpenAPI at `/v3/api-docs`, Swagger UI at `/swagger-ui.html` (disabled in `prod` unless `API_DOCS_ENABLED=true`).

## Authentication strategy (implemented, see [auth.md](auth.md))

- Access token: short-lived JWT in an HttpOnly, Secure, SameSite=Lax cookie.
- Refresh token: opaque random value, stored **hashed**, rotated on every use, reuse of a rotated token revokes the whole family; cleared on logout.
- CSRF: double-submit cookie (`XSRF-TOKEN` readable by JS, echoed in `X-XSRF-TOKEN`).
- Nothing sensitive is kept in `localStorage`.
- The browser only talks to the Next.js origin. `/api/v1/*` is rewritten to Spring Boot, so cookies are first-party in every environment. Production needs the frontend and API reachable through the same site (the rewrite) or sibling subdomains.
- Implemented in Phase 1b with the properties above; limitations are listed in auth.md.

## Files and storage (implemented, see [storage.md](storage.md))

- `FileStorage` interface with a local-filesystem implementation (default) and an S3-compatible one (S3, Cloudflare R2, MinIO) selected by `lifelab.storage.type`.
- Uploads are validated by content, re-encoded, stripped of metadata and stored under server-generated keys. Files are served through the API, which enforces visibility; storage paths are never exposed.

## Frontend

- App Router route groups: `(marketing)` landing, `(app)` authenticated shell. `(auth)` holds login, register, forgot/reset password and e-mail confirmation. `(app)/layout.tsx` wraps pages in `AuthGuard` (a UX guard; the backend authorises every request).
- One API client (`src/lib/api/client.ts`): same-origin, credentials included, CSRF header, single-flight refresh on 401 with one retry, errors normalised to `ApiError`.
- `src/lib/navigation.ts` is the single source of truth for sidebar, mobile nav and dashboard shortcuts.
- `features/settings` (profile, avatar, password, account deletion) follows the `features/auth` layout: `api.ts`, `hooks.ts`, `schemas.ts`, `components/`.
- Placeholder pages for unbuilt modules say so explicitly and show no fake data.
- Next.js `cacheComponents` is **off**: the app is private, per-user and client-driven, so it would add constraints for no gain.

## Decisions and deviations to know about

| Topic | Decision |
|---|---|
| Spring Boot version | 3.5.16, as required by the spec. Spring Initializr now only offers 4.x, and the 3.5 line is past its open-source support window. It still resolves from Maven Central; plan a move to Boot 4 once springdoc, MapStruct and Testcontainers integrations are verified against it. |
| `npm` peer dependencies | `frontend/.npmrc` sets `legacy-peer-deps=true`: the shadcn CLI's Babel packages otherwise cause `ERESOLVE` on every install. `vite` is therefore declared explicitly. |
| Polymorphic social targets | `likes`, `comments`, `bookmarks`, `reports` will use `(target_type, target_id)`; integrity enforced in services and a CHECK on `target_type`. |
| Feed | Pull-based query over followed users' public content. |
