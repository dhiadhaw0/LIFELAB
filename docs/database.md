# Database

PostgreSQL 16, schema owned exclusively by Flyway (`backend/src/main/resources/db/migration`).
Hibernate only validates it (`ddl-auto: validate`), so a mismatch between an entity and a migration fails at startup.

## Migrations

| Version | Content |
|---|---|
| V1 | `citext` extension, `set_updated_at()` trigger function |
| V2 | Identity: `roles`, `users`, `user_roles`, `user_profiles`, `refresh_tokens`, `verification_tokens`, `password_reset_tokens` |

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
