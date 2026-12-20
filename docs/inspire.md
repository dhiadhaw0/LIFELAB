# Inspire: Idea Box and creative challenges

Phase 4b. Two small, **private** features for the moments before a project exists. Nothing here is public, shared,
ranked or compared.

## Idea Box

A place to put thoughts that arrive at odd moments: a title, an optional note (up to 5000 characters), an optional
area (Write, Read, Create, Explore, Grow), a status (`NEW`, `EXPLORING`, `DONE`, `SHELVED`) and a pin.

| Method | Path | |
|---|---|---|
| GET | `/api/v1/ideas?status&area&q&page&size` | Pinned first, then most recently touched. `q` looks in title and note; `%` and `_` are ordinary characters |
| POST | `/api/v1/ideas` | 201. At most 2000 ideas per person (422 beyond) |
| GET / PUT / DELETE | `/api/v1/ideas/{id}` | PUT replaces the details and needs `version` (400 without it, 409 when stale) |
| PUT | `/api/v1/ideas/{id}/status` | `{status}` |
| PUT | `/api/v1/ideas/{id}/pin` | `{pinned}` |

Another person's idea is a 404, never a 403.

## Challenges

A few days of doing one small thing. A challenge is **never failed**: a missed day can always be caught up, and a
challenge can be let go and picked up again.

| Method | Path | |
|---|---|---|
| GET | `/api/v1/challenges/catalog` | Five ready-made 7-day challenges (write, make, wander, curious, kind), a prompt for each day. Static content kept in code |
| GET | `/api/v1/challenges?status&page&size` | Summaries with `doneDays` |
| POST | `/api/v1/challenges` | From the catalogue (`catalogKey`) or custom (`title`, `totalDays` 3 to 60). `startDate` defaults to the caller's today, up to 30 days either side |
| GET | `/api/v1/challenges/{id}?today=` | Every day from 1 to N, with `done`, `note`, `unlocked`, and `todayNumber` |
| PUT | `/api/v1/challenges/{id}/days/{n}` | `{note?, today}`. Ticks day n; ticking again only replaces the note |
| DELETE | `/api/v1/challenges/{id}/days/{n}?today=` | Takes a tick back; a completed challenge becomes active again |
| PUT | `/api/v1/challenges/{id}/status` | `ACTIVE` or `LET_GO` only |
| DELETE | `/api/v1/challenges/{id}` | Removes the challenge and its days |

Rules, all enforced on the server:

- A day can be ticked once it has come (`startDate + n - 1 <= today`); a later day is a 422 "has not come yet". Day 0 or
  beyond the length is a 404. Nothing can be ticked while a challenge is let go.
- Doing every day sets `COMPLETED` and `completedOn`. `COMPLETED` cannot be requested, only earned (400).
- At most 5 challenges are `ACTIVE` at once (also when picking one up again); at most 200 challenges per person.
- `today` is the caller's own calendar day. The server accepts it only within one day of its own date, so the browser's
  day is used without letting a client move time freely (same rule as Grow's habits).

## Data

Migration `V11__inspire.sql`: `ideas`, `challenges`, `challenge_days` (`UNIQUE (challenge_id, day_number)`, `CHECK
((status = 'COMPLETED') = (completed_on IS NOT NULL))`). All cascade with the owner. Statuses and areas are `CHECK`ed.

## Integration

- **Search:** `InspireSearch` (kinds `IDEA`, `CHALLENGE`, module `INSPIRE`). Ideas open `/inspire`, challenges
  `/inspire/challenges/{id}`.
- **Statistics:** `InspireStats` (ideas kept, ideas made real, challenges completed and going, challenge days done).
- Both use the existing `common.search` / `common.stats` seams, so ArchUnit keeps `inspire..` independent of `search..`,
  `stats..`, `journey..` and `connect..` (and the other way round).

## Frontend

`/inspire` (idea box: new, edit, pin, move along, filter by status and area, search, delete with confirmation) and
`/inspire/challenges` (list by status, ready-made challenges, your own) with `/inspire/challenges/{id}` (the days, notes,
undo, let go / pick up, delete). A dashboard card shows the challenges going and the latest idea. "Inspire" is in the menu.

## Limitations

1. Challenges are **not** shown on My Life Journey: they are small and frequent, and a completed one would be one moment.
   That can be added later through `MomentSource`.
2. The catalogue is English only and fixed in code; there is no way to share or publish a challenge.
3. A challenge has no reminders or notifications.
4. Ideas are not linked to the project, goal or article they may become; the area only offers a shortcut to that module.
