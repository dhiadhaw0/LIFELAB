# Connect

Phase 3. People, sharing and discovery: opt-in public profiles, following, likes, comments, saved items, a feed,
notifications and reports. Everything else in LIFELAB stays private; Connect only ever touches what its owner has
already made public (a **published article** or a **PUBLIC experience**) and the profile its owner chose to open.

## Principles

- **Opt-in.** `user_profiles.public_profile` is `false` by default. A profile that is not public is a **404 for
  everyone, its owner included**, exactly like one that does not exist, so its existence is never revealed.
- **Nothing private leaks.** Public views show a name, a picture and a bio, never an e-mail address (`Identity`,
  `PublicProfileView`). Every public item is resolved through the content module that owns it, at read time, so
  unpublishing, making an experience private, or going private yourself takes effect on the next request.
- **Only two kinds of content are shareable:** `ARTICLE` (Write, published) and `EXPERIENCE` (Explore, `PUBLIC`). Read,
  Create, Grow and the Write journal are private modules and have no Connect surface.

## Architecture: the same seam as Journey

`com.lifelab.common.connect.PublicContentSource` (`type`, `find`, `findAll`, `latestByAuthors`, `countByAuthors`) is
implemented by `write.service.ArticleContent` and `explore.service.ExperienceContent`; each answers only for content
that is public *right now*. The connect module's `ContentCatalog` merges every implementation Spring finds, so Connect
depends on no content module and no content module depends on Connect (both enforced by ArchUnit, together with the
existing rule that controllers never touch repositories or entities).

`NotificationService` lives in `com.lifelab.notification` and is called synchronously by Connect actions; there is no
event bus yet.

## What can be done

| | Who | Rules |
|---|---|---|
| Open or close your profile | Signed in | `PUT /users/me/visibility` `{publicProfile}`. Returns the fresh user. |
| Find people | Signed in | `GET /profiles?q=` public profiles by name, alphabetical, case-insensitive; `%`, `_`, `\` are literal. |
| Read a profile and what it shared | **Anyone** | `GET /profiles/{id}`, `GET /profiles/{id}/content` (newest first). 404 when private. |
| Follow / unfollow | Signed in | `POST /follows {userId}`, `DELETE /follows?userId=`. Idempotent. Yourself: 422. A private or unknown person: 404. Up to 1000 followed. |
| Followers / following | Signed in | `GET /profiles/{id}/followers` and `/following`. Only people with a public profile are **listed**; the totals count everyone. |
| Feed | Signed in | `GET /feed`: public content of the public people you follow, newest first. |
| Like | Signed in | `POST /likes {targetType,targetId}` returns the new `Engagement`; `DELETE /likes?targetType=&targetId=`. Idempotent. `GET /likes?...` returns the counts and your own flags and is public. |
| Comment | Read: **anyone**; write: signed in | `GET/POST /comments`, `DELETE /comments/{id}`. 1 to 1000 characters, plain text, flat, oldest first. The author or the content's owner may delete; anyone else gets 404. |
| Save | Signed in | `POST/DELETE /bookmarks`, `GET /bookmarks`. Private. An item that stopped being public stays in the list as "no longer public" and can only be removed. Up to 2000. |
| Notifications | Signed in | `GET /notifications?unreadOnly=`, `GET /notifications/unread-count`, `PUT /notifications/{id}/read`, `POST /notifications/read-all`. Someone else's: 404. |
| Report | Signed in | `POST /reports {targetType: ARTICLE｜EXPERIENCE｜COMMENT｜PROFILE, targetId, reason, details}`. 404 if you cannot see it, 422 if it is your own, 409 if you already have an open report on it. |
| Moderate | **Administrators** | `GET /admin/reports?status=` (OPEN by default), `PUT /admin/reports/{id}` `{status: RESOLVED｜DISMISSED, note, removeComment}`. 403 for everyone else. |

Notifications: `FOLLOWED` and `LIKED` are announced **once** per (recipient, actor, target), even if the person
unfollows and follows again, or unlikes and likes again (a unique partial index backs it); every `COMMENTED` notifies.
Nobody is told about their own actions.

Every response that depends on who is asking carries `Cache-Control: no-cache, private` and `Vary: Cookie`.

## Data (V10)

`user_profiles.public_profile`, and the tables `follows`, `content_likes`, `bookmarks`, `comments`, `notifications`,
`reports`. See [database.md](database.md). Likes, bookmarks, comments and reports point at content by `(target_type,
target_id)` with **no foreign key** (the content lives in other modules); user columns cascade, so deleting an account
removes everything that person did and every notification about it.

## Frontend

- `/connect` (feed), `/connect/people` (search and follow), `/connect/saved`, `/connect/notifications` (with unread
  badge on the tab and next to "Connect" in the menu, polled once a minute).
- `/u/[id]`: a public profile, server-checked (404 when private) and filled in by the browser (follow state). Tabs for
  what was shared, and, when signed in, followers and following.
- Under `/p/[id]` and `/x/[id]`: like, save, report and the comments. Signed out, the counts stay visible and the
  actions become a "Log in" link that returns to the page.
- Settings gets a "Privacy" section with the public profile switch. The dashboard has a "From your community" card.
- Comments are rendered as text (React escapes them); the e2e test posts markup and checks it is shown literally.

## Limitations (deliberate, tracked)

1. Likes, comments, bookmarks and reports about deleted content leave orphan rows. They are invisible, since every read
   resolves through the content sources; a cleanup job is not built.
2. Profile URLs use the user id; there are no handles.
3. Followers and following pages can be short, because private-profile people are filtered after paging. Totals count
   all follows.
4. Moderation is API-only (no admin interface), and an administrator can remove a reported comment but cannot unpublish
   content. There is no blocking or muting, no comment editing, no replies.
5. An experience is dated by its last change (`updatedAt`) in feeds.
6. Feed and profile content are merged in memory over a window: `(page + 1) * size` may not exceed 1000 (400 beyond).
7. The rate limiter matches exact paths, so `POST` on `/follows`, `/likes`, `/bookmarks`, `/comments`, `/reports` is
   limited (120, 300, 300, 60 and 20 per hour per address) but `DELETE /comments/{id}` is not.
8. Notifications are created synchronously; there is no e-mail or push delivery.
