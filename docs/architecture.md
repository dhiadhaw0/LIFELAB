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

## Write module (implemented, see [write.md](write.md))

- Articles and private journal entries in one `posts` table; Markdown content, rendered without raw HTML.
- Optimistic locking on every save; published articles are readable anonymously at `GET /posts/{id}`, everything else is a 404.

## Read module (implemented, see [read.md](read.md))

- Books with status, progress and dates kept consistent by `BookService` and by database `CHECK` constraints; notes and quotations, ordered reading lists, saved links and a statistics endpoint. Everything is owner-scoped and another user's resource is a 404.
- Saved links are stored as pasted and **never fetched by the server** (no SSRF surface, no scraping).
- `ModuleBoundaryTest` also forbids `read..` and `write..` from reaching into another module's `repository`/`entity` packages; they use the public services (`FileService`).
- `features/read` follows the same layout as `features/write`; the Read pages are route-based (`/read`, `/read/{id}`, `/read/lists`, `/read/links`) under a shared sub-navigation.

## Create module (implemented, see [create.md](create.md))

- Projects with steps, materials and tools, photos and a cross-project gallery. `ProjectLifecycle` is the one place where status, progress (derived from the steps) and dates are tied together; database `CHECK` constraints back the same invariants. Everything is owner-scoped and another user's resource is a 404.
- `ModuleBoundaryTest` also forbids `create..` from reaching into another module's `repository`/`entity` packages.
- `features/create` follows the same layout as `features/read`. The generic pieces both modules use (`ProgressBar`, `MonthBars`, date and plural formatting) live in `components/common` and `lib/format`.

## Explore module (implemented, see [explore.md](explore.md))

- Experiences (places, activities, trips) with a status (wishlist, planned, visited), photos with a cover, a rating once visited, favourites and a cross-experience gallery. Owner-scoped; another user's private experience is a 404.
- A second public read after Write: `GET /api/v1/experiences/{id}` is `permitAll`, answers only for a `PUBLIC` experience (or its owner) and keeps the photo files public or private in step with the experience. The public page is `app/x/[id]`, rendered on the server without credentials.
- The map is optional and passive: a plain OpenStreetMap link built in the browser, no API call and no embed.
- `ModuleBoundaryTest` also forbids `explore..` from reaching into another module's `repository`/`entity` packages.
- Listings that must keep undated or unrated rows last put the ordering inside the `Specification` (`ExperienceSpecifications.orderedBy`): Spring Data does not support null precedence on criteria queries.
- `StarRating` moved to `components/common` (Read re-exports it) next to `ProgressBar` and `MonthBars`.

## Grow module (implemented, see [grow.md](grow.md))

- Goals with steps, weekly objectives, habits with day logs, a journal of four kinds and a daily mood check-in. **Entirely private**: no visibility column, no public endpoint, another user's data is a 404.
- Gentle by construction: a goal can be "let go" (never "failed"), habits only store days that were done, an open today never breaks a streak.
- The client sends its local `today` (accepted within ±1 day of the server date); `GrowDates` centralises the date rules, and `GrowOverviewService` answers the Today page in one call.
- `ModuleBoundaryTest` also forbids `grow..` from reaching into another module's `repository`/`entity` packages.

## My Life Journey (implemented, see [journey.md](journey.md))

- The timeline is **derived**: each module implements `common.journey.MomentSource` for its own milestones (published article, finished book, completed project, visited experience, achieved goal, small win) and the journey module merges them, so nothing is copied or can go stale. The only table is `life_moments`, the moments a person writes by hand.
- ArchUnit enforces that `journey..` knows no other feature module and that no module depends on it.
- Private to its owner; recaps of a month or a year are computed on request.

## Connect (implemented, see [connect.md](connect.md))

- Profiles are **opt-in public**. Shareable content is only a published article and a `PUBLIC` experience, reached through `common.connect.PublicContentSource` (implemented by Write and Explore), the same seam as Journey, so Connect depends on no content module and none depends on it (ArchUnit).
- Follows, likes, comments, bookmarks and reports reference content by type and id with no cross-module foreign key; reads resolve through the content sources, so anything that stops being public disappears at once.
- Notifications (`com.lifelab.notification`) are created synchronously by Connect actions, deduplicated for follows and likes.
- Public reads (a profile, what it shared, comments, counts) are `permitAll` with an optional viewer and never cached across users.

## Search and statistics (implemented, see [search-and-stats.md](search-and-stats.md))

- Computed on request through `common.search.SearchSource` and `common.stats.StatsSource`, implemented by each module; no index, no copy, owner-scoped. ArchUnit keeps `search..` and `stats..` independent of every content module.

## Inspire (implemented, see [inspire.md](inspire.md))

- A private content module (Idea Box, challenges). It joins search and statistics through the same `common` seams as the other content modules and is not on My Life Journey (documented limitation).

## Assistant (implemented, optional, see [assistant.md](assistant.md))

- Off unless configured. It depends on no other module (ArchUnit-enforced both ways) and sees only the text a person submits, with per-request consent. The model provider sits behind `AssistantClient`. Nothing it receives or returns is stored or logged; only a daily counter is kept.

## Frontend

- App Router route groups: `(marketing)` landing, `(app)` authenticated shell. `(auth)` holds login, register, forgot/reset password and e-mail confirmation. `(app)/layout.tsx` wraps pages in `AuthGuard` (a UX guard; the backend authorises every request).
- One API client (`src/lib/api/client.ts`): same-origin, credentials included, CSRF header, single-flight refresh on 401 with one retry, errors normalised to `ApiError`.
- `src/lib/navigation.ts` is the single source of truth for sidebar, mobile nav and dashboard shortcuts.
- `features/settings` (profile, avatar, password, account deletion) follows the `features/auth` layout: `api.ts`, `hooks.ts`, `schemas.ts`, `components/`.
- `features/write` holds the editor (autosave hook, Markdown formatting helpers, cover and tag inputs), the list and the dashboard card. `app/p/[id]` is the public, server-rendered article page; `components/common/markdown.tsx` is the only place Markdown is rendered.
- Placeholder pages for unbuilt modules say so explicitly and show no fake data.
- Next.js `cacheComponents` is **off**: the app is private, per-user and client-driven, so it would add constraints for no gain.

## Decisions and deviations to know about

| Topic | Decision |
|---|---|
| Spring Boot version | 3.5.16, as required by the spec. Spring Initializr now only offers 4.x, and the 3.5 line is past its open-source support window. It still resolves from Maven Central; plan a move to Boot 4 once springdoc, MapStruct and Testcontainers integrations are verified against it. |
| `npm` peer dependencies | `frontend/.npmrc` sets `legacy-peer-deps=true`: the shadcn CLI's Babel packages otherwise cause `ERESOLVE` on every install. `vite` is therefore declared explicitly. |
| Polymorphic social targets | `likes`, `comments`, `bookmarks`, `reports` will use `(target_type, target_id)`; integrity enforced in services and a CHECK on `target_type`. |
| Feed | Pull-based query over followed users' public content. |
