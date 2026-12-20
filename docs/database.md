# Database

PostgreSQL 16, schema owned exclusively by Flyway (`backend/src/main/resources/db/migration`).
Hibernate only validates it (`ddl-auto: validate`), so a mismatch between an entity and a migration fails at startup.

## Migrations

| Version | Content |
|---|---|
| V1 | `citext` extension, `set_updated_at()` trigger function |
| V2 | Identity: `roles`, `users`, `user_roles`, `user_profiles`, `refresh_tokens`, `verification_tokens`, `password_reset_tokens` |
| V3 | `stored_files` (metadata of uploaded files) |
| V4 | Write: `post_categories` (8 seeded), `tags`, `posts`, `post_tags` |
| V5 | Read: `books`, `reading_notes`, `reading_progress`, `saved_links`, `reading_lists`, `reading_list_books`; `BOOK_COVER` file purpose |
| V6 | Create: `projects`, `project_steps`, `project_materials`, `project_images`; `PROJECT_COVER` file purpose |
| V7 | Explore: `experiences`, `experience_images` |
| V8 | Grow: `goals`, `goal_milestones`, `weekly_objectives`, `habits`, `habit_logs`, `journal_entries`, `mood_entries` |
| V9 | Journey: `life_moments` |
| V10 | Connect: `user_profiles.public_profile`, `follows`, `content_likes`, `bookmarks`, `comments`, `notifications`, `reports` |
| V11 | Inspire: `ideas`, `challenges`, `challenge_days` |
| V12 | Assistant: `assistant_usage` (daily counter only; no text is stored) |

Further modules add their own migrations in the phase that implements them.

## Identity model (V2)

```mermaid
erDiagram
    users ||--|| user_profiles : has
    users ||--o{ user_roles : has
    roles ||--o{ user_roles : grants
    users ||--o{ refresh_tokens : owns
    users ||--o{ verification_tokens : owns
    users ||--o{ password_reset_tokens : owns
    users ||--o{ stored_files : owns
    users ||--o{ posts : writes
    post_categories ||--o{ posts : classifies
    posts ||--o{ post_tags : has
    tags ||--o{ post_tags : labels
    stored_files ||--o| posts : "cover"
    stored_files ||--o| user_profiles : "avatar"

    users {
        uuid id PK
        varchar email UK "lower-case, CHECK email = lower(email)"
        varchar password_hash "BCrypt"
        boolean email_verified
        boolean enabled
        timestamptz last_login_at
    }
    user_profiles {
        uuid id PK
        uuid user_id FK,UK
        varchar display_name
        varchar bio
        uuid avatar_file_id FK "nullable, ON DELETE SET NULL"
    }
    stored_files {
        uuid id PK
        uuid owner_id FK "ON DELETE CASCADE"
        varchar storage_key UK "server generated: purpose/uuid.ext"
        varchar original_filename "display only"
        varchar content_type "decided from the bytes"
        bigint size_bytes
        int width
        int height
        varchar purpose "AVATAR, POST_COVER, PROJECT_IMAGE, EXPERIENCE_IMAGE, ATTACHMENT"
        varchar visibility "PRIVATE (default) or PUBLIC"
        timestamptz created_at
    }
    posts {
        uuid id PK
        uuid author_id FK "ON DELETE CASCADE"
        varchar kind "ARTICLE or JOURNAL"
        varchar status "DRAFT, PRIVATE, PUBLISHED"
        varchar title
        varchar subtitle
        text content "Markdown"
        varchar excerpt "derived on save"
        int word_count "derived on save"
        smallint category_id FK
        uuid cover_file_id FK,UK "ON DELETE SET NULL"
        timestamptz published_at
        bigint version "optimistic lock"
    }
    post_categories {
        smallint id PK
        varchar slug UK
        varchar name
    }
    tags {
        uuid id PK
        varchar name UK "lower-case"
    }
    post_tags {
        uuid post_id PK,FK
        uuid tag_id PK,FK
    }
    roles {
        smallint id PK
        varchar name UK "USER, ADMIN"
    }
    refresh_tokens {
        uuid id PK
        uuid user_id FK
        uuid family_id "one family per login"
        varchar token_hash UK "SHA-256, never the token"
        timestamptz expires_at
        timestamptz revoked_at
        uuid replaced_by
    }
    verification_tokens {
        uuid id PK
        uuid user_id FK
        varchar token_hash UK
        timestamptz expires_at
        timestamptz used_at
    }
    password_reset_tokens {
        uuid id PK
        uuid user_id FK
        varchar token_hash UK
        timestamptz expires_at
        timestamptz used_at
    }
```

### Key decisions

- **Deletion:** every table that belongs to a user uses `ON DELETE CASCADE` from `users`, so deleting an account removes all of its data.
- **E-mail uniqueness** is enforced by a plain unique constraint plus a lower-case CHECK; the application normalises before every lookup. (A `citext` column was avoided because comparing it with JDBC text parameters can silently become case-sensitive.)
- **Token secrets are never stored**, only SHA-256 digests. A database leak does not yield usable tokens.
- **Cross-module references are plain UUID columns** (for example `refresh_tokens.user_id`), enforced by foreign keys in the database but not modelled as JPA relations, which keeps module boundaries clean.
- **Files:** `stored_files` (V3) holds metadata only; the bytes live behind the `FileStorage` abstraction (see [storage.md](storage.md)). `storage_key` is generated by the server, never derived from user input. Deleting a user cascades to their file rows; the account-deletion service removes the blobs too.
- **Posts (V4):** `CHECK (kind = 'ARTICLE' OR status <> 'PUBLISHED')` makes it impossible for a journal entry to be public even through direct SQL; `CHECK (status <> 'PUBLISHED' OR published_at IS NOT NULL)` keeps the publication date honest; `UNIQUE (cover_file_id)` guarantees a cover belongs to one post so deleting that post can safely delete its file. See [write.md](write.md).
- **Books (V5):** the book's state is guarded by `CHECK` constraints as well as by the service: `status = 'PLANNED'` ⇒ `current_page = 0`, `status = 'COMPLETED'` ⇒ `finished_on` is set, `current_page <= total_pages`, `finished_on >= started_on`, rating 1 to 5. `UNIQUE (cover_file_id)` gives one cover per book. `reading_progress` is an append-only delta log (feeds "pages in 30 days"). Reading lists keep their order in `reading_list_books.position`, with an explicit entity instead of a JPA element collection so a reorder can never hit a primary-key clash; list names are unique per user ignoring case. Saved-link URLs are checked with a `CHECK` on the scheme and are unique per user. See [read.md](read.md).
- **Projects (V6):** like books, a project's state is guarded by `CHECK` constraints as well as by `ProjectLifecycle`: planned ⇒ 0%, completed ⇒ 100% with `completed_on`, `completed_on` only when completed, `target_date >= start_date`, `completed_on >= start_date`, budget not negative, 3-letter currency. `project_steps.done` and `done_at` must agree. A photo's step must belong to the same project: `project_images (project_id, step_id)` references `project_steps (project_id, id) ON DELETE SET NULL (step_id)`, so deleting a step keeps the photo (PostgreSQL 15+ column list). `UNIQUE (cover_file_id)` and `UNIQUE (file_id)` give one use per file. See [create.md](create.md).
- **Experiences (V7):** `CHECK` constraints back the service rules: a rating (1 to 5) only when `status = 'DONE'`, latitude and longitude both null or both set and within range, `end_date >= start_date`, an end date needs a start date. Only one photo per experience can be the cover (partial unique index `WHERE is_cover`), and `UNIQUE (file_id)` gives one use per file. A partial index on `visibility = 'PUBLIC'` serves the public page. See [explore.md](explore.md).
- **Grow (V8):** all private, no visibility column, everything cascades from `users`. `CHECK`s back the service rules: goal progress 0 to 100, `(status = 'ACHIEVED') = (achieved_on IS NOT NULL)`, a step is done exactly when `done_at` is set, `UNIQUE (goal_id, position)`, an objective's `week_start` is a Monday (`isodow = 1`), habit `target_per_week` 1 to 7, `UNIQUE (habit_id, log_date)`, journal `minutes` only for an `ACTIVITY` (1 to 1440), mood 1 to 5 and `UNIQUE (owner_id, entry_date)`. See [grow.md](grow.md).
- **Journey (V9):** only `life_moments` (a person's own timeline entries, cascading from `users`, title not blank). The timeline itself has no table: it is computed from the other modules' data. See [journey.md](journey.md).
- **Connect (V10):** `user_profiles.public_profile` (default `false`, partial index on the public ones). `follows` has `UNIQUE (follower_id, followee_id)` and `CHECK (follower_id <> followee_id)`; `content_likes` and `bookmarks` have `UNIQUE (user_id, target_type, target_id)` and a target type of `ARTICLE` or `EXPERIENCE`; `comments.body` is 1 to 1000 characters and not blank. `notifications` has `CHECK (recipient_id <> actor_id)` and a unique partial index so a `FOLLOWED` or `LIKED` is stored once per (recipient, actor, target). `reports` has `CHECK ((status = 'OPEN') = (resolved_at IS NULL))` and a unique partial index allowing one open report per (reporter, target). Content targets have **no foreign key** (they live in other modules); user columns cascade. See [connect.md](connect.md).
- **Inspire (V11):** `ideas` (`area` null or one of five, `status` NEW/EXPLORING/DONE/SHELVED, `pinned`, `@Version`), `challenges` (`total_days` 3 to 60, `status` ACTIVE/COMPLETED/LET_GO, `CHECK ((status = 'COMPLETED') = (completed_on IS NOT NULL))`) and `challenge_days` (`UNIQUE (challenge_id, day_number)`, note up to 500). All cascade with the owner. See [inspire.md](inspire.md).
- **Assistant (V12):** `assistant_usage (user_id, day, uses)`, primary key `(user_id, day)`, `uses >= 0`, cascades with the user. It is only a counter for the daily limit: no request or reply text is ever stored. See [assistant.md](assistant.md).
