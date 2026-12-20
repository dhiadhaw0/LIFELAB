# Security review (Phase 5a)

A review of the whole application against its own design, with what was checked, what was changed, and what is **not**
covered. It is a review by the people who built it, backed by automated tests; it is not an independent audit or a
penetration test.

## What was checked, and how

| Area | Check | Result |
|---|---|---|
| Every API endpoint requires a session unless deliberately public | `EndpointAccessTest` reads every mapping from the running application, calls each one with no session (with a valid CSRF pair, so CSRF is not what stops it), and requires `401` for everything outside an explicit public list of 7 reads plus the `/auth` endpoints | Pass. A new endpoint is private unless it is added to that list **and** to `SecurityConfig` |
| Ownership | Every module has tests where a second person gets `404` on the first person's resources (never `403`, which would reveal existence) | Pass (existing per-module tests) |
| Error bodies leak nothing | `SecurityHeadersTest`: an unknown route and a malformed body produce no exception names, packages or stack frames; errors are RFC 9457 JSON | Pass |
| Response headers | Private answers carry `Cache-Control: no-store`, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY` (`SecurityHeadersTest`); pages carry the headers below (`e2e/security.spec.ts`) | Pass |
| CSP is enforced and does not break the app | Every page of the application is loaded under the policy and the browser console is checked for violations; a foreign script injected into a page is blocked | Pass |
| Cookies | `lifelab_access` and `lifelab_refresh` are `HttpOnly`, `SameSite` (Lax and Strict); the refresh cookie is limited to `/api/v1/auth`; page scripts cannot read either | Pass |
| CSRF | A state-changing call with a valid session but no `X-XSRF-TOKEN` answers `403` | Pass |
| Dependencies (frontend) | `npm audit --omit=dev` | 0 known vulnerabilities on 2026-12-21 |
| Secrets | Search of the working tree for key and private-key patterns; `.env*` are ignored except `.env.example`; the assistant key and `JWT_SECRET` come only from the environment | None found |
| Logs | Reviewed every log statement that mentions e-mail, token, text or body | No personal data or secret is logged. The assistant logs only an HTTP status code on failure |
| Rate limiting | See below | One defect fixed, one gap closed |

## Changes made in this phase

1. **Content-Security-Policy and HSTS** on every page (`frontend/next.config.ts`): `default-src 'self'`, no `object-src`,
   `base-uri 'self'`, `form-action 'self'`, `frame-ancestors 'none'`, images only from this origin, `data:` and `blob:`,
   `connect-src 'self'`; `Cross-Origin-Opener-Policy: same-origin`; `Strict-Transport-Security: max-age=31536000` in
   production builds (without `includeSubDomains`, so it cannot affect other sites on the same domain; add it
   deliberately if you want it).
2. **Rate limiting did not cover most write endpoints.** Rules match one exact path, so `PUT /posts/{id}`,
   `POST /posts/{id}/publish`, `PUT /challenges/{id}/days/{n}` and the like had no limit at all. There is now a general
   ceiling for every state-changing request that has no specific rule: 900 per 5 minutes per client address
   (`lifelab.rate-limit.default-writes`), sized so an editor that autosaves every few seconds never reaches it.
3. **A defect in the limiter itself.** Its periodic clean-up judged *every* counter by the window of whichever request
   triggered it, so a counter for a one-hour rule (for example registrations, 5 per hour) could be forgotten after a
   few minutes of other traffic, which would have let a client exceed the limit. Each counter now remembers its own
   window. Regression test: `RateLimiterTest.aPurgeNeverForgetsALongWindowBecauseAShortOneTriggeredIt`.
4. **`Retry-After` on limits hit inside a service** (the assistant's daily allowance), not only on limits hit by the
   request filter.

## Known limits and decisions left to you

1. **CSP still allows inline scripts and styles.** Next.js writes its bootstrap and streaming scripts inline. A
   nonce-based policy (no `'unsafe-inline'` for scripts) needs a per-request proxy and fully dynamic rendering of every
   page, which costs caching and was not done. The remaining protection against injected markup is that user content is
   never rendered as HTML (Markdown with raw HTML and images disabled, links `noopener noreferrer nofollow ugc`).
2. **The rate limiter is in memory and per instance.** With more than one backend instance the limits are per
   instance, and they reset on restart. Scaling out needs a shared store (for example Redis). The client address is
   only trustworthy when the application is reachable only through your reverse proxy (`server.forward-headers-strategy=native`
   in production): see [deployment.md](deployment.md).
3. **Limits are per client address.** Several people behind one address share a budget (the general ceiling is
   deliberately generous); one person can use several addresses. Login and registration also have their own, tighter
   rules, but there is no per-account lockout.
4. **Backend dependencies were not scanned.** No Maven vulnerability scanner was run (the usual one needs to download
   an external vulnerability database and was not set up). The CI workflow in [deployment.md](deployment.md) is the
   place to add it. Spring Boot 3.5.x is current at the time of writing.
5. **No penetration test, no fuzzing, no third-party review.** The automated checks above show the design holds where
   it was tested; they do not prove the absence of other flaws.
6. **Uploads** are validated (type sniffed from content, size, decoded pixel budget, re-encoded images), reviewed in
   Phase 2a and not re-tested here. There is no antivirus scan; files are never executed or served inline as HTML.
7. **Swagger UI and API docs** are on in development and **off in production** unless `API_DOCS_ENABLED=true`.
8. **E-mail** is only as secure as your SMTP provider; verification and reset links are single-use and expire (see
   [auth.md](auth.md)).
