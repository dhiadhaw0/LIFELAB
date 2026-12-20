# Create module

Phase 2c-1. A workshop for hands-on projects (woodworking, painting, ceramics, handmade objects, drawing,
photography, home decoration): details, steps, materials and tools, a budget, photos, notes and a final result.
Everything here is **private to its owner**. Sharing a project publicly is Connect's job (phase 3).

## Projects

| Status | Meaning | Rules |
|---|---|---|
| `PLANNED` | An idea or a plan | Progress is always 0. A start date may be planned for later. |
| `IN_PROGRESS` | Being worked on | The start date is set to today when it begins, if it has none or it lies in the future. |
| `PAUSED` | Put aside | Keeps its progress and dates. |
| `COMPLETED` | Finished | Progress is 100 and a completion date is set (today unless given; never in the future, never before the start). |

`ProjectLifecycle` is the single place where status, progress and dates are tied together, and database `CHECK`
constraints back the invariants (planned ⇒ 0%, completed ⇒ 100% with a completion date, only a completed project has
one, expected date not before the start, budget not negative, 3-letter currency), so direct SQL cannot create an
impossible project either.

**Progress follows the steps as soon as there are any**, and a hand-set percentage is honoured only while nothing else
decides it (a started project without steps). Concretely:

- ticking the first step of a planned project starts it; unticking or adding a step to a completed project reopens it
  (back to `IN_PROGRESS`, completion date cleared);
- ticking the last step does **not** complete the project on its own. The page offers "Mark as completed", because only
  the maker knows when it is truly finished;
- completing a project **ticks every remaining step**, so "completed" always means nothing is left to do;
- a project with finished steps cannot go back to `PLANNED` (422: pause it instead); the status select on the page and
  `PUT /projects/{id}/status` use the same rules as editing the project;
- a percentage sent in a PUT is ignored for planned, completed and step-driven projects (no error, so the page can
  safely send back what it received).

`PUT /projects/{id}` is a full replacement and **`version` is required** (409 when stale, like Write and Read). Absent
optional fields are cleared; an absent `status` or `progressPercent` means "unchanged". The project page builds every
PUT from the project as the server last returned it, so saving the notes never clears the other fields.

## Steps, materials and tools

- **Steps** (up to 100): title, optional details, done flag with a timestamp. Ordered by `position`; reordering sends the
  complete list of step ids (400 if it is not exactly the project's steps). Deleting a step keeps its photos in the
  gallery (their step is cleared by the database).
- **Materials and tools** (up to 200): kind, name, optional quantity (free text such as "2 m"), optional cost, and a "have it"
  flag. The project reports `materialsCost` (the sum of listed costs) next to `estimatedBudget`, in the project's currency.
  There is deliberately **no cross-project total**: projects may use different currencies.

## Photos and the gallery

A photo is a file uploaded with purpose `PROJECT_IMAGE`, then attached to a project by id (up to 100 per project) with an
optional caption, an optional step of the **same project** (enforced by a composite foreign key as well as the service)
and a "finished piece" flag. A file belongs to one photo only (409), must be the owner's and of the right purpose.
Deleting a photo, the project or the account deletes the files. The cover has its own purpose, `PROJECT_COVER`, and is
independent of the photos.

`GET /projects/gallery` gathers every photo across projects, newest first, optionally for one project or only the
finished pieces. Files are served only to their owner (a photo URL is a 404 for anyone else).

## API (all authenticated, owner-scoped; someone else's resource is a **404**)

| Method and path | Notes |
|---|---|
| `GET /api/v1/projects` | Filters `status`, `category` (case-insensitive), `difficulty`, `q` (title or description, `%`/`_` literal); sort `updated` / `created` / `title` / `target` / `progress`; `dir`, `page`, `size` (max 50). Summaries carry `stepCount` and `stepsDone`. |
| `POST /api/v1/projects` | `{ title, description?, category?, status?, difficulty?, progressPercent?, startDate?, targetDate?, completedOn?, estimatedBudget?, budgetCurrency?, notes?, finalResult?, coverFileId? }` |
| `GET` / `PUT` / `DELETE /api/v1/projects/{id}` | GET returns steps, materials and photos. PUT needs `version`. |
| `PUT /api/v1/projects/{id}/status` | `{ status }`; progress and dates follow. |
| `GET /api/v1/projects/stats` | Counts per status, completed this year, photos, the five projects in progress, completions per month (12 months), categories. |
| `GET /api/v1/projects/categories` | `[{ category, count }]` |
| `GET /api/v1/projects/gallery` | `projectId`, `finalOnly`, `page`, `size` (max 60). |
| `POST /api/v1/projects/{id}/steps`, `PUT` / `DELETE .../steps/{stepId}`, `PUT .../steps/order` | `{ title, description?, done? }`, `{ stepIds }` |
| `POST /api/v1/projects/{id}/materials`, `PUT` / `DELETE .../materials/{materialId}` | `{ kind, name, quantity?, cost?, acquired? }` |
| `POST /api/v1/projects/{id}/images`, `PUT` / `DELETE .../images/{imageId}` | `{ fileId, caption?, stepId?, finalPhoto? }`; PUT replaces caption, step and flag. |

Rate limit (per client, per hour, on the collection path): projects 200.

## Frontend

Route-based sections with a sub-navigation: `/create` (dashboard and project grid), `/create/new`, `/create/{id}`,
`/create/gallery`. The dashboard's "Current projects" card uses the same data.

Accessibility notes: progress is a real `role="progressbar"`, steps and materials are labelled checkboxes, the monthly
chart has a text equivalent, reordering uses "Move up/down" buttons rather than drag and drop, every destructive action
asks twice, and photos have alt text (the caption, or the project's name).

## Known limits

- No public sharing yet (phase 3), no drag-and-drop ordering, no reordering of photos (they are in the order added).
- The category is free text with suggestions. The budget is one amount per project, not a ledger of expenses.
- Photos are JPEG or PNG, up to 10 MB. Rate limiting matches exact paths only (creation of projects).
