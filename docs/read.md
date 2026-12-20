# Read module

Phase 2b-2. A personal library: books and their progress, notes and quotations, reading lists, saved links and a
reading dashboard. Everything here is **private to its owner**; nothing in Read is ever public.

## Books

| Status | Meaning | Rules |
|---|---|---|
| `PLANNED` ("Want to read") | On the list | Current page is always 0; no dates. |
| `READING` | In progress | `startedOn` defaults to today the first time. No finish date. |
| `COMPLETED` | Finished | A finish date is always set; when the page count is known the current page is set to the last page. |

Status, pages and dates are kept consistent by `BookService` **and** by database `CHECK` constraints
(planned ⇒ page 0, completed ⇒ finish date, current page ≤ total pages, finish not before start, rating 1 to 5), so
direct SQL cannot create an impossible book either.

Progress has its own endpoint, and the status follows the page:

- page > 0 on a planned book starts it; page 0 puts it back to planned and clears its dates;
- reaching the last page (when the length is known) completes it; going back from the last page reopens it;
- a page beyond the last page is a 422. Without a page count a book can never finish by itself;
- every change of page appends a row to `reading_progress` (page and delta). This is an append-only log used for
  "pages in the last 30 days"; it is **not** a per-session history you can browse.

`PUT /books/{id}` is a full replacement and **`version` is required**. A stale version is a 409 (optimistic locking,
same behaviour as Write). The book page always builds the PUT from the book as the server last returned it, so
changing the status or the rating never silently clears the other fields.

## Notes and quotations

One table (`reading_notes`, `type` = `NOTE` or `QUOTE`) with optional page number (must not exceed the page count).
Listed newest first, filterable by type. They are deleted with the book.

## Reading lists

Named, ordered lists of books (names unique per user, ignoring case; up to 200 books). Order is stored explicitly
(`position`) and changed by sending the full new order, which must contain exactly the same books (400 otherwise).
Adding a book that is already in the list is harmless. Only your own books can be added. Deleting a list never deletes
its books, and deleting a book removes it from every list.

## Saved links

URLs to read later, stored exactly as pasted: `http` or `https` only, with a host, no embedded credentials, at most
2048 characters, unique per user (409 for a duplicate). The title defaults to the site name (host without `www.`).
The server **never fetches a saved URL** (no title scraping, no previews), which removes server-side request forgery
from the picture. In the browser they open in a new tab with `rel="noopener noreferrer nofollow"`.

## Covers

Uploaded through the normal file endpoint with purpose `BOOK_COVER`, then attached by id. They must be the owner's,
of the right purpose, and used by one book only (409 otherwise). Replacing or removing a cover, or deleting the book or
the account, deletes the file. Covers are always private files.

## API (all authenticated, owner-scoped; someone else's resource is a **404**)

| Method and path | Notes |
|---|---|
| `GET /api/v1/books` | Filters `status`, `category` (case-insensitive), `q` (title or author, `%`/`_` literal), `minRating`; sort `updated` / `created` / `title` / `author` / `rating`; `dir`, `page`, `size` (max 50). Summaries omit the review. |
| `POST /api/v1/books` | `{ title, author?, category?, totalPages?, status?, rating?, review?, startedOn?, finishedOn?, coverFileId? }` |
| `GET` / `PUT` / `DELETE /api/v1/books/{id}` | PUT needs `version`. |
| `PUT /api/v1/books/{id}/progress` | `{ currentPage }`; returns the book with its new status. |
| `GET /api/v1/books/stats` | Counts per status, pages read, pages in 30 days, completed this year, average rating, notes, quotations, unread links, the five books in progress, completions per month (12 months), categories. |
| `GET /api/v1/books/categories` | `[{ category, count }]` |
| `GET` / `POST /api/v1/books/{id}/notes` (`?type=`), `PUT` / `DELETE .../notes/{noteId}` | |
| `GET` / `POST /api/v1/reading-links`, `PUT` / `DELETE /{id}` | `read`, `q`, `page`, `size` filters. |
| `GET` / `POST /api/v1/reading-lists`, `GET` / `PUT` / `DELETE /{id}` | |
| `POST /api/v1/reading-lists/{id}/books`, `DELETE .../books/{bookId}`, `PUT .../books/order` | `{ bookId }`, `{ bookIds }` |

Rate limits (per client, per hour, on creation): books 200, saved links 200, lists 100.

## Frontend

Route-based sections with a sub-navigation: `/read` (dashboard and library), `/read/new`, `/read/{id}`,
`/read/lists`, `/read/lists/{id}`, `/read/links`. The dashboard's "Currently reading" card uses the same data.

Accessibility notes: progress is a real `role="progressbar"` with a value, the rating is a radio group (choosing the
selected star again clears it), the monthly chart has a text equivalent, reordering uses "Move up/down" buttons rather
than drag and drop, and every destructive action asks twice.

## Known limitations (deliberate, for now)

- **Links are never fetched**, so there is no automatic title, cover or reading-time for a saved link.
- **Categories are free text per book** (a datalist suggests the ones you already use). "Fiction" and "fiction" filter
  together but are listed as typed.
- **Reading history is a delta log only**: it feeds the 30-day figure and nothing else; there is no chart of daily pages
  and no per-session timer.
- **Reading lists hold books only**, not links.
- **Rating and review are unrestricted**: you can rate a book you have not started.
- **Moving a planned book to "reading" through the status menu** sets the start date to today but leaves the page at 0
  (use progress to set the page).
- **Rate limiting matches exact paths**, so only the collection endpoints (create) are limited, not `PUT`/`DELETE` by id.
- **A cover uploaded but never attached** stays as an orphaned private file (same orphan limitation as storage).
- **No import** (Goodreads, ISBN lookup) and no barcode scan; covers are uploaded by hand.
