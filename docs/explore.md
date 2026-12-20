# Explore module

Phase 2c-2. A personal journal of places visited, trips and activities, with a wishlist for the ones still to come:
details, dates, an optional location, photos, a rating once lived, tips for others, favourites, and an optional public
page. Experiences are **private by default**; making one public is an explicit choice by its owner.

## Experiences

| Field | Notes |
|---|---|
| `kind` | `PLACE`, `ACTIVITY` or `TRIP` |
| `status` | `WISHLIST` (a wish), `PLANNED` (a date or intention), `DONE` (shown as "Visited") |
| `title` | Required, up to 200 characters |
| `description`, `tips` | Free text (20 000 and 5 000 characters). The tips are the "personal recommendation" |
| `location`, `category` | Free text. The category is suggested from the user's own categories and a short list |
| `latitude`, `longitude` | Optional, **both or neither** (422 otherwise), within ±90 / ±180 |
| `startDate`, `endDate` | Optional; an end needs a start (422) and cannot be before it |
| `rating` | 1 to 5, **only for a visited experience**; dropped when the experience is not `DONE` |
| `favorite` | Boolean |
| `visibility` | `PRIVATE` (default) or `PUBLIC` |

Rules in the service, backed by `CHECK` constraints in V7 so direct SQL cannot create an impossible row (rating only
when `DONE`, coordinates as a pair and in range, end not before start, end needs a start):

- Marking an experience `DONE` dates it **today** when it has no start date, and a visited experience **cannot be dated in
  the future** (422, "A visited experience cannot be dated in the future"). A wishlist or planned one can be.
- `PUT /experiences/{id}` is a full replacement and **`version` is required** (409 when stale, like the other modules).
  Absent optional fields, including the rating, are cleared; an absent `kind`, `status`, `visibility` or `favorite` means
  "unchanged". The page builds every PUT from the experience as the server last returned it, so rating a place never
  clears its coordinates.
- Status, visibility and favourite also have their own single-field endpoints; each returns the whole experience.

## Photos and the gallery

A photo is a file uploaded with purpose `EXPERIENCE_IMAGE`, then attached to an experience by id (up to 60 per
experience) with an optional caption and a **cover** flag. A file belongs to one photo only (409), must be the owner's
and of the right purpose. The cover flag is exclusive (a partial unique index allows one per experience); **while no photo
is flagged, the first one is the cover**, and `coverUrl` is the source of truth for both lists and pages. Deleting a
photo, the experience or the account deletes the files.

`GET /experiences/gallery` gathers every photo across experiences, newest first, optionally for one experience.

## Sharing

`PUT /experiences/{id}/visibility` (or the `visibility` field of a PUT) makes an experience `PUBLIC` or `PRIVATE`.
The photo files follow it: they are switched to public or private together with the experience, so a public page can show
its pictures and a private one never leaks them.

- `GET /api/v1/experiences/{id}` is the one public endpoint of the module. The owner sees their experience whatever its
  visibility; **everyone else, signed in or not, only sees a `PUBLIC` one and gets a 404 for the rest** (the same answer
  as for an id that does not exist). Responses are `Cache-Control: private, no-cache` with `Vary: Cookie`.
- A reader receives `mine: false`, the author's display name and avatar (never their e-mail) and the photos.
- The public page is `/x/{id}`, rendered on the server without credentials, so it can only show what an anonymous
  visitor may see. Turning an experience private takes the page and its photo URLs offline at once (404).
- The page asks for confirmation before making an experience public.

## Maps (optional)

No map service is called. When an experience has coordinates, or only a place name, the page shows a plain
**"View on OpenStreetMap" link** built in the browser (`mlat`/`mlon`, or a search query). Nothing is loaded from
OpenStreetMap until the reader clicks it, no key is needed, and nothing about the experience is sent to a third party. An
embedded or interactive map can be added later behind a setting without changing the data model.

## API (owner-scoped unless noted; someone else's private experience is a **404**)

| Method and path | Notes |
|---|---|
| `GET /api/v1/experiences` | Filters `status`, `kind`, `category` (case-insensitive), `favorite`, `visibility`, `q` (title, location or description, `%`/`_` literal); sort `updated` / `created` / `title` / `date` / `rating`; `dir`, `page`, `size` (max 50). **Undated or unrated experiences come last in both directions.** |
| `POST /api/v1/experiences` | `{ title, kind?, status?, description?, tips?, location?, category?, latitude?, longitude?, startDate?, endDate?, rating?, favorite?, visibility? }` |
| `GET /api/v1/experiences/{id}` | **Public** for a `PUBLIC` experience; see Sharing. |
| `PUT` / `DELETE /api/v1/experiences/{id}` | PUT needs `version`. |
| `PUT /api/v1/experiences/{id}/status` · `/visibility` · `/favorite` | `{ status }`, `{ visibility }`, `{ favorite }` |
| `GET /api/v1/experiences/stats` | Counts per status, favourites, visited this year, photos, the next 5 planned and the last 5 visited, visits per month (12 months), categories. |
| `GET /api/v1/experiences/categories` | `[{ category, count }]` |
| `GET /api/v1/experiences/gallery` | `experienceId`, `page`, `size` (max 60). |
| `POST /api/v1/experiences/{id}/images`, `PUT` / `DELETE .../images/{imageId}` | `{ fileId, caption?, cover? }`; PUT replaces the caption and leaves `cover` unchanged when absent. |

Rate limit (per client, per hour, on the collection path): experiences 200.

## Frontend

Route-based sections with a sub-navigation: `/explore` (overview, status tabs, filters and the grid), `/explore/new`,
`/explore/{id}`, `/explore/gallery`, plus the public `/x/{id}`. The dashboard's "Recent experiences" card uses the same
data. `ExperienceFacts` renders the description of an experience for both the owner's page and the public page, so a
reader sees exactly what the owner sees, minus the controls.

Accessibility notes: the rating is a radio group (choosing the selected star again clears it) and a read-only rating is
one labelled image, favourites use `aria-pressed`, the monthly chart has a text equivalent, the external map link says it
opens in a new tab, every destructive action asks twice, and photos have alt text (the caption, or the experience's name).

## Known limits

- No collaborative trips, itineraries or day-by-day plans, and no embedded map. A trip is one experience with a date range.
- A public experience is reachable by its link only; it is not listed or searchable anywhere until Connect (phase 3).
- The category is free text. Photos are JPEG or PNG, up to 10 MB; the 60-photo cap is enforced but not covered by a test.
  Rate limiting matches exact paths only (creation of experiences).
