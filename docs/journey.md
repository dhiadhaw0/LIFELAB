# My Life Journey

Phase 2d. One chronological timeline of the milestones across LIFELAB, the moments a person adds by hand, and a recap
of any month or year. It is **private to its owner**: nothing on it is ever public, even when the thing it points to
(a published article) is.

## What appears on the timeline

| Kind | Module | Comes from | Dated by |
|---|---|---|---|
| `ARTICLE_PUBLISHED` | Write | A published article (never a draft, never a private journal entry) | Publication day (UTC) |
| `BOOK_FINISHED` | Read | A book with status `COMPLETED` | `finishedOn` |
| `PROJECT_COMPLETED` | Create | A project with status `COMPLETED` | `completedOn` |
| `EXPERIENCE_VISITED` | Explore | An experience with status `DONE` | End date, else start date |
| `GOAL_ACHIEVED` | Grow | A goal with status `ACHIEVED` (never paused or let go) | `achievedOn` |
| `WIN_NOTED` | Grow | A Grow journal entry of kind `ACHIEVEMENT` | Entry date |
| `LIFE_MOMENT` | Journey | What the person wrote on their timeline | Chosen day |

Reflections, gratitude notes, activities, moods and habits are **never** shown: they stay in Grow.

## Why the timeline is derived, not stored

The roadmap called this "event-driven". The timeline is instead **computed from the modules' own data when it is
read**. Every module implements `com.lifelab.common.journey.MomentSource` for the milestones it owns (`ArticleMoments`,
`BookMoments`, `ProjectMoments`, `ExperienceMoments`, `GoalMoments`, `WinMoments`, and `LifeMomentService` for the
journey module itself) and the journey module merges every implementation Spring finds.

- Nothing is copied, so nothing goes stale: unpublishing an article, taking a goal out of "achieved", un-finishing a
  book or deleting any of them removes it from the timeline with no event to retract.
- No backfill: data that existed before the module appears at once.
- Modules stay decoupled. ArchUnit enforces that `journey..` knows no other feature module and that no module depends
  on `journey..`; the only shared vocabulary is `common.journey` (`Moment`, `MomentKind`, `MomentSource`).
- The cost is a query per kind on each request. That is fine for personal data and is bounded (below). If a stored
  feed is ever needed, `MomentSource` is the seam where events would be emitted instead.

## API (all authenticated, owner-scoped)

- `GET /api/v1/journey?module=&from=&to=&page=&size=`: the timeline, newest first (`PageResponse`). `module` is one of
  `WRITE`, `READ`, `CREATE`, `EXPLORE`, `GROW`, `JOURNEY`; `from`/`to` are inclusive dates. `size` is at most 50.
  Pages are merged across modules, so the window is bounded: `(page + 1) * size` may not exceed 2000 (400 otherwise,
  "narrow the dates"). Equal dates sort by importance, then id.
- `GET /api/v1/journey/recap?year=&month=`: `year` defaults to this year; `month` (1 to 12) is optional. Returns `total`,
  `activeDays`, `byKind` (every kind, zeros included), `months` (always the 12 months of the year, so a monthly recap
  shows where it sits), and up to 6 `highlights`: the biggest milestones first (life moments, goals, projects, books,
  experiences, articles, small wins), shown by date. Years 1900 to 2100. The recap reads at most 2000 moments of each
  kind for the year.
- `POST /api/v1/journey/moments`, `PUT/DELETE /api/v1/journey/moments/{id}`: a person's own moments.
  `title` (required, up to 200), `note` (up to 2000), `date` (required, not later than the server's tomorrow, else 422).
  `PUT` is a full replacement with a required `version` (409 when stale); an absent note is cleared. Up to 2000 per
  person. Another user's moment is a 404.

## Data

V9 adds only `life_moments` (cascades from `users`; `CHECK` that the title is not blank). See [database.md](database.md).

## Frontend

`/journey` (timeline grouped by month, filter by part of LIFELAB and by year, add/edit/delete your own moments),
`/journey/recap` (year and month picker, counts by kind, month-by-month bars, highlights). Each milestone links to the
thing it is about; a life moment is edited in place. The dashboard's "Activity timeline" card shows the latest four.
Code: `src/features/journey`. `MonthBars` gained a `period` caption.

## Tests actually run

- Backend `JourneyApiTest` (18) and two new ArchUnit rules.
- Frontend Vitest: `schemas.test.ts`, `format.test.ts`, `timeline-page.test.tsx`.
- Playwright `e2e/journey.spec.ts` (desktop + mobile, real backend): milestones from Grow and Explore appear and leave
  by themselves, own moments, filters, recap by year and month, dashboard card, 401 when logged out.

## Known limitations

- Dates of published articles use the UTC day, so an article published late in the evening can fall on the next day
  for someone far from UTC.
- Only the six kinds above are milestones; there is no way yet to pin an arbitrary item to the timeline.
- Own moments have a title, a note and a day: no images or categories yet.
- Going back further than 2000 moments needs the year filter.
- The recap does not look at mood, habits or reading volume.
