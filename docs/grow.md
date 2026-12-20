# Grow module

Phase 2c-3. Personal goals with steps, daily habits, weekly objectives, a journal (reflections, gratitude, achievements,
activities) and a mood check-in. It is meant to **motivate without pressure or guilt**, and it is for general well-being
only: **it is not medical advice and does not diagnose or treat anything** (every Grow page carries that note).

## Privacy

Grow is **100% private**. No table has a visibility column and there is no public endpoint. Every route needs a session and
is scoped to its owner; another user's goal, habit, entry or objective answers **404**, exactly like a missing one.
Deleting an account cascades to all of it (V8 `ON DELETE CASCADE` from `users`).

## Wording and rules that keep it gentle

- Goal statuses are `ACTIVE` ("In focus"), `ACHIEVED`, `PAUSED` ("On pause") and `LET_GO` ("Let go"). There is no "failed".
- Habits never record a missed day: only the days that were done are stored. An unticked today does not break a streak
  (it counts back from today, or from yesterday while today is still open). Any of the last 366 days can be ticked or unticked.
- Dates are the user's own calendar. The client sends its local `today`; the server accepts it within ±1 day of its own date
  (else 400). Log, entry and check-in dates may be at most the server's today + 1 (else 422).

## Goals

`GET/POST /api/v1/goals`, `GET/PUT/DELETE /api/v1/goals/{id}`, `PUT /api/v1/goals/{id}/status`,
`POST /api/v1/goals/{id}/milestones`, `PUT/DELETE /api/v1/goals/{id}/milestones/{mid}`.

- Progress: done/total **steps** when the goal has steps, 100 when `ACHIEVED`, otherwise set by hand (0 to 100). On `PUT`,
  an absent `progressPercent` means unchanged, so the computed figure is never written back. Up to 50 steps per goal.
- `ACHIEVED` records `achievedOn` (the server's today); leaving it clears it. When every step is done the page offers
  "Mark as achieved" but never does it on its own.
- `PUT` is a full replacement and `version` is required (409 when stale). Business rules answer 422.

## Weekly objectives

`GET/POST /api/v1/objectives?week=&today=`, `PUT/DELETE /api/v1/objectives/{id}`. A week is normalised to its Monday; up to
50 per week; an objective can point at one of your goals (a goal that is not yours gives 404; deleting the goal keeps the
objective, `ON DELETE SET NULL`).

## Habits

`GET/POST /api/v1/habits?archived=&today=`, `PUT/DELETE /api/v1/habits/{id}`, `POST /api/v1/habits/{id}/logs`,
`DELETE /api/v1/habits/{id}/logs/{date}`.

- `targetPerWeek` 1 to 7, up to 50 habits. Each habit comes back with `doneToday`, `weekCount`, `currentStreak`,
  `last30Count` and `doneDates` for the last 14 days. Marking is idempotent; an archived habit cannot be marked (422).
- The strip of days shows 14 days on wide screens and the last 7 on a phone.

## Journal

`GET/POST /api/v1/journal` (filters `kind`, `q`, `from`, `to`, `page`, `size`), `GET/PUT/DELETE /api/v1/journal/{id}`.

- Kinds: `REFLECTION`, `GRATITUDE`, `ACHIEVEMENT`, `ACTIVITY`. Content is required; `minutes` (1 to 1440) only exists for
  an `ACTIVITY` and is dropped otherwise. Search matches title and content.
- `/grow/journal?new=KIND` opens the composer on that kind (the Today page links to it).

## Mood

`GET /api/v1/mood?from&to&today` (at most 366 days), `PUT/DELETE /api/v1/mood/{date}`. One check-in per day:
mood 1 to 5 (Tough, Low, Okay, Good, Great), optional energy 1 to 5, optional note up to 2000 characters. `PUT` upserts the
whole check-in. The chart shows 30 days; a day without a check-in is just a short quiet bar.

## Today (`GET /api/v1/grow/overview?today=`)

One call for the home page: counts (goals in focus, habits done today, objectives this week, achieved this year), the
three top goals, today's mood and this month's journal counts per kind.

## Frontend

Routes under `/grow`: `/` (Today), `/goals`, `/goals/[id]`, `/habits`, `/journal`, `/mood`, with a route-based tab bar.
The dashboard shows a "Personal goals" card (`GoalsInFocus`). Code lives in `src/features/grow`.

## Tests actually run

- Backend `GrowApiTest`: 47 MockMvc + Testcontainers tests (auth, validation, progress rules, statuses, DB `CHECK`s,
  409, listing and filters, ownership 404s, habits, journal, mood, overview, account deletion).
- Frontend Vitest: `schemas.test.ts`, `format.test.ts`, `habits-page.test.tsx`.
- Playwright `e2e/grow.spec.ts` (desktop + mobile, real backend): goal with steps to achieved/let go, habits, weekly
  objectives, journal CRUD with filters and search, mood check-in and 401s when logged out, dashboard card.

## Known limitations

- Steps cannot be renamed or reordered (add, tick, delete only).
- Streaks look back 366 days at most.
- "Today" for habits and mood comes from the client date (±1 day tolerance).
- The rate limiter matches exact paths only (`/api/v1/goals`, `/habits`, `/objectives`, `/journal`).
- The 50-habit cap is enforced but not covered by a test.
- Nothing can be shared or made public, by design.
