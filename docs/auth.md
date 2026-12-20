# Authentication and session strategy

## Overview

| Concern | Mechanism |
|---|---|
| Passwords | BCrypt (cost 12). Policy: 10-72 bytes (BCrypt ignores anything beyond 72), a letter plus a number or symbol. Same policy on client and server. |
| Access token | JWT (HS256, 15 min) in the `lifelab_access` cookie: `HttpOnly`, `SameSite=Lax`, `Secure` (off only for plain-HTTP localhost), path `/`. Carries only user id and roles. |
| Refresh token | 256-bit random opaque value in the `lifelab_refresh` cookie: `HttpOnly`, `SameSite=Strict`, `Secure`, **path `/api/v1/auth` only**. Stored as a SHA-256 hash. 30-day lifetime. |
| Rotation | Every refresh consumes the token and issues a new one in the same *family*. Presenting an already-used token revokes the whole family (theft/replay response). |
| CSRF | Double-submit cookie: the server sets a JS-readable `XSRF-TOKEN` cookie; every non-GET request must echo it in `X-XSRF-TOKEN`. |
| CORS | Only the configured frontend origin, with credentials. In practice the browser only talks to the Next.js origin (see below). |
| Storage in the browser | Nothing sensitive in `localStorage`/`sessionStorage`. JavaScript can never read either auth token. |
| Rate limiting | Sliding window per client address on login, register, forgot/reset password, resend and verify. 429 + `Retry-After`. |
| Authorisation | Deny-by-default filter chain, `@PreAuthorize` role checks, and ownership scoping in services via `CurrentUser`. |

## Same-origin proxy

The browser calls `/api/v1/*` on the **Next.js** origin; Next rewrites to Spring Boot (`BACKEND_URL`).
That keeps the cookies first-party, so no third-party-cookie or cross-site `SameSite` issues in dev or prod.
In production serve the frontend and API behind the same site (the rewrite, or sibling subdomains of one domain).

## Endpoints (`/api/v1/auth`, all public but CSRF-protected)

| Method + path | Result |
|---|---|
| `GET /csrf` | 204, sets `XSRF-TOKEN` |
| `POST /register` | 202 always (generic) |
| `POST /verify-email` `{token}` | 204, or 400 `INVALID_TOKEN` |
| `POST /resend-verification` `{email}` | 202 always |
| `POST /login` `{email,password}` | 200 + user + cookies; 401 `INVALID_CREDENTIALS`; 403 `EMAIL_NOT_VERIFIED` / `ACCOUNT_DISABLED` |
| `POST /refresh` | 204 + rotated cookies; 401 clears cookies |
| `POST /logout` | 204, revokes the token family, clears cookies |
| `POST /forgot-password` `{email}` | 202 always |
| `POST /reset-password` `{token,newPassword}` | 204; signs out every device; 400 `INVALID_TOKEN` |

`GET /api/v1/users/me` returns the signed-in user (401 when anonymous).

## Account-enumeration resistance

- Register, resend and forgot-password answer identically for known and unknown addresses. For an address that
  already has an account, the real owner receives an e-mail instead.
- Registration hashes the password in every branch, and login compares against a dummy hash for unknown users,
  so response time does not reveal whether an address exists.
- Wrong password and unknown e-mail return byte-identical bodies (apart from the timestamp).
- E-mail is sent asynchronously so mail latency cannot be used as a signal either.

## One-time tokens

Verification (24 h) and reset (1 h) tokens are random, single-use, stored hashed, and superseded when a new one is
issued. A completed password reset marks the address verified (the mailbox was proven) and revokes all refresh tokens.

## Known limitations (deliberate, tracked)

1. **Access tokens are stateless**: a stolen access token works until it expires (max 15 min). Logout and password reset revoke refresh tokens immediately; the access token then simply lapses.
2. **Concurrent refresh from two tabs** presents the same refresh token twice, which looks like replay and ends the session. The client already shares one refresh call within a tab; cross-tab coordination (BroadcastChannel or a short server-side grace window) is a follow-up.
3. **Rate limiter is in-memory** (correct for one instance). Scaling out needs a shared store such as Redis.
4. **No account lockout or MFA.** Per-account lockout would let an attacker lock out victims; revisit together with MFA.
5. **Reset/verification tokens travel in URLs.** Pages that read them load no third-party resources, and the Referrer-Policy limits leakage; the Content-Security-Policy (see [security.md](security.md)) allows no other origin.
6. Behind a reverse proxy, set `server.forward-headers-strategy=native` (already on in `prod`) so rate limiting sees real client addresses, and only expose the app through that proxy.
