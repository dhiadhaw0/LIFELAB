# Write module

Phase 2b-1. Two kinds of writing share one model:

| Kind | Can be public? | Purpose |
|---|---|---|
| `ARTICLE` | Yes, once published | Blog posts, technical and fintech articles |
| `JOURNAL` | **Never** | Private journal entries. Enforced three times: the API refuses to publish, the service checks the kind, and a database `CHECK` constraint rejects `status = PUBLISHED` for a journal row. |

## Status

`DRAFT` (still writing) → `PRIVATE` (finished, only me) → `PUBLISHED` (anyone with the link).

- Saving (`POST`/`PUT /posts`) can only set `DRAFT` or `PRIVATE`. Sending `PUBLISHED` is a 400.
- `POST /posts/{id}/publish` requires an article with a title and some content (422 otherwise) and sets
  `publishedAt` on the first publication only. `POST /posts/{id}/unpublish` makes it `PRIVATE` again; the original
  `publishedAt` is kept if it is republished.
- A published article can be edited live (readers see changes as soon as they are saved) but cannot be blanked, and
  its status cannot be changed by saving.

## Content: Markdown, not HTML

Content is stored as **Markdown text** and rendered with `react-markdown`: raw HTML is shown as inert text, `javascript:`
links are dropped, images are not rendered at all (a remote image would let an author track readers), and links open
with `noopener noreferrer nofollow ugc`. The editor is a distraction-free textarea with a formatting toolbar
(headings, bold, italic, link, quote, lists, code), keyboard shortcuts and a live preview.

*Decision to revisit:* a WYSIWYG editor (for example TipTap) would feel more "rich", but it stores HTML or JSON that
must be sanitised on every path before another user's browser sees it. Markdown keeps the stored data harmless by
construction and is portable. If WYSIWYG is wanted later it can sit on top of the same Markdown.

## API

| Method and path | Auth | Notes |
|---|---|---|
| `GET /api/v1/posts` | yes | Own posts only. Filters `kind`, `status`, `category` (slug), `tag`, `q` (title, subtitle, content; `%`/`_` are literal), sort `updated` / `created` / `published` / `title`, `dir`, `page`, `size` (max 50). Summaries never include the content. |
| `POST /api/v1/posts` | yes | `{ kind, title?, subtitle?, content?, category?, tags?, coverFileId?, status? }`. A new post may start empty. |
| `GET /api/v1/posts/{id}` | public | The author sees any of their posts; everyone else only sees `PUBLISHED`, and **404** for the rest. `Cache-Control: private, no-cache`, `Vary: Cookie`. |
| `PUT /api/v1/posts/{id}` | author | Full replacement; **`version` is required** (optimistic lock, 409 when stale). |
| `DELETE /api/v1/posts/{id}` | author | Also deletes the cover file. |
| `POST /api/v1/posts/{id}/publish`, `/unpublish` | author | See above. |
| `GET /api/v1/posts/stats`, `/tags`, `/categories` | yes | Counts by status and kind plus total words; own tags with usage; the eight seeded categories. |

Public reading page: `/p/{id}` (server rendered, no credentials, `generateMetadata` for the title and excerpt).

## Behaviours worth knowing

- **Optimistic locking.** Every save carries the `version` from the last response. If another tab or device saved in
  between, the save is rejected with 409 and the editor stops autosaving and offers *Reload*, so neither version is
  silently lost. (Verified end to end with two browser tabs.)
- **Autosave.** 2 s after the last keystroke; one save in flight at a time, edits made during a save are saved
  afterwards, a failure is never retried in a loop, publishing first flushes pending edits and is cancelled if they
  cannot be saved, and the browser warns before closing with unsaved changes.
- **Covers.** Uploaded through the normal file endpoint (`POST_COVER`), then attached by id. They must be the author's own,
  of the right purpose, and used by one post only. A cover is `PRIVATE` while the article is not public, becomes `PUBLIC`
  when it is published (or when a cover is added to a published article) and `PRIVATE` again on unpublish. Replacing or
  removing a cover, or deleting the post, deletes the file.
- **Tags.** Up to 5 per post, lower-cased, spaces become hyphens, letters/digits/hyphens only. The `tags` table is shared
  by name, but listing is always scoped to the caller's own posts, so one user's private tags are never visible to another.
  Creation is a race-free `INSERT ... ON CONFLICT DO NOTHING`.
- **Excerpt, word count and reading time** are derived on save from the plain text of the Markdown.
- **Account deletion** removes posts and tag links (cascade) and the cover files.

## What a public reader sees

Only for `PUBLISHED` articles: the article itself and the author's id, display name and avatar. Nothing else about the
author is exposed. This is the first place user information becomes public; the full profile privacy design is Phase 3.

## Known limitations (deliberate, for now)

- **No revision history.** "Writing history" is the list grouped by month with timestamps and statistics, not a version
  history of each text.
- **Scheduling is not built** (listed as a future enhancement in the brief).
- **Search is a simple case-insensitive substring match.** Fine for a personal library; proper full-text search is Phase 4.
- **"Published" sort** puts unpublished posts first in descending order (Criteria queries cannot say `NULLS LAST`); use it with `status=PUBLISHED`.
- **Empty drafts** are created when "New article" is clicked, and an abandoned one stays in the list until deleted.
- **A cover uploaded but never attached** stays as an orphaned private file (same orphan limitation as storage).
- **Rate limiting matches exact paths**, so only `POST /api/v1/posts` is limited (120/h); `PUT`/`DELETE` by id are not yet.
- **Unused tags are not cleaned up** (rows in `tags` with no posts remain; they are invisible).
- The word count shown under the editor is a quick client estimate; the list shows the server's count.
