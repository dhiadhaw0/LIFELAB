# Performance (Phase 5b)

What was measured, what is guarded by tests, and what has **not** been measured. Everything here comes from a local
machine, a local PostgreSQL and a production build of the frontend: it shows shape and regressions, not real-world speed.

## Backend: no N+1 queries

`QueryCountTest` turns on Hibernate statistics and reads each list for a person with 2 items and for a person with 14.
The number of SQL statements must be **identical**. It is, for every list:

| List | Statements (2 items / 14 items) |
|---|---|
| articles, journal posts, projects, experiences, goals, habits | 2 / 2 |
| books, saved links, grow journal, ideas | 1 / 1 |

and for the views that assemble several modules, whose count must also stay under 80:

| View | Statements |
|---|---|
| `/stats` | 33 / 33 |
| `/search` | 10 / 10 |
| `/journey` (timeline) | 14 / 14 |
| `/grow/overview` | 10 / 10 |
| `/journey/recap` | 7 / 7 |

Nothing needed fixing. A new list that loads a relation per item now fails this test.

**Not done:** no load test, no test with large data (thousands of rows per person), no `EXPLAIN` review of the indexes
against realistic volumes, no connection-pool tuning. The indexes were designed with each module's queries
(see [database.md](database.md)); they have not been proven at scale. `/stats` at 33 statements is the heaviest view and
is the first candidate for caching or a single aggregate query if it ever becomes slow.

## Frontend: first-load budgets

`e2e/performance.spec.ts` loads pages cold (cache disabled) in Chromium and reads the transferred bytes and the
Largest Contentful Paint and Cumulative Layout Shift from the browser. Measured on 2026-12-21 (compressed JavaScript):

| Page | JS | All | Requests | LCP | CLS |
|---|---|---|---|---|---|
| Landing | 162 to 244 KB | 268 to 364 KB | 13 to 23 | 0.7 to 1.7 s (cold browser start) | 0 |
| Login | 254 KB | 372 KB | 25 | 0.2 s | 0 to 0.007 |
| Dashboard | 322 to 365 KB | 463 to 532 KB | 51 to 74 | 0.2 to 0.4 s | 0 |
| Write, Read, Grow, Inspire, Search, Stats, Journey, Connect | 245 to 401 KB | 369 to 577 KB | 33 to 78 | 0.2 s | 0 to 0.26 |

Budgets that fail the test: 450 KB of JavaScript, LCP 2.5 s, layout shift 0.1.

- **Fixed:** `/stats` shifted by 1.7 (a 256 px placeholder replaced by six sections, with the year card pushed down
  beneath it). The year card now appears only after the numbers, and the shift is 0.
- **Known exception:** `/read` shifts by 0.12 to 0.26 for a person with an empty library, because the reading
  dashboard shows a placeholder and then disappears when there is nothing to show. Reserving space would hurt everyone
  who has books, so the test allows 0.3 for that route.
- **Weight:** about 250 to 400 KB of compressed JavaScript on every signed-in page is on the heavy side for a
  first visit (React, TanStack Query, the UI primitives and the pages' client components). The shared bundle dominates;
  per-page code is small. Candidates if it matters: lazy-load the Markdown renderer and editor toolbar, server-render more
  of each page. Not done.

**Not done:** no Lighthouse run, no throttled network or CPU (a phone on 4G will be much slower than these numbers), no
real-user monitoring. Images are re-encoded on upload and capped (2048 px, avatars 512 px) but no responsive variants
are produced, so a phone downloads the same file as a desktop.
