# Files and storage

Phase 2a. Everything a user uploads (avatars now; post covers, project images, attachments in later phases) goes
through one module, `com.lifelab.storage`.

## Layers

| Piece | Job |
|---|---|
| `FileStorage` | Three operations: `put`, `open`, `delete`, addressed by an opaque key. |
| `LocalFileStorage` | Default. Writes under `lifelab.storage.local.root-dir` (`./uploads`, git-ignored). Writes are atomic (temp file + move). |
| `S3FileStorage` | `lifelab.storage.type=s3`. AWS SDK v2 against S3, Cloudflare R2 or MinIO (`endpoint`, path-style addressing, no mandatory checksums for R2/MinIO compatibility). Fails at startup when bucket or credentials are missing. |
| `ImageProcessor` | Validates and re-encodes images (see below). |
| `FileService` | Rules: ownership, visibility, size limits, cleanup. The only class controllers call. |
| `StoredFile` (`stored_files`) | Metadata row: owner, key, content type, size, dimensions, purpose, visibility. |

## What an upload goes through

1. Size is checked first (`PAYLOAD_TOO_LARGE`, 413): 5 MB for avatars, 10 MB otherwise.
2. **The bytes decide the type**, not the filename or the `Content-Type` header. Only JPEG and PNG are accepted as
   images; PDF only for `ATTACHMENT`. Anything else is `UNSUPPORTED_MEDIA_TYPE` (415), so SVG and HTML cannot be uploaded.
3. The pixel count is read from the header and refused above 30 megapixels **before decoding**, so a tiny file that
   expands to gigabytes (decompression bomb) never gets allocated.
4. The image is decoded and **re-encoded**: EXIF orientation is applied, then all metadata (GPS, device serials,
   comments) is dropped, and the image is limited to 2048 px. Avatars are cropped to a square (at most 512 px,
   never upscaled). A file that is a valid signature with a corrupt body is `INVALID_FILE` (400).
5. The storage key is generated (`<purpose>/<uuid>.<ext>`) and validated again before every storage call; the user's
   filename is kept only as a display name with path components stripped. Path traversal is not possible by construction.

## Visibility and serving

- Files are served by `GET /api/v1/files/{id}`, never from a storage URL, so the API always decides who sees what.
- `PRIVATE` (default for generic uploads): only the owner. Anyone else, signed in or not, gets **404**, the same as
  for a file that does not exist, so ids cannot be probed.
- `PUBLIC` (avatars; later, files attached to published content): anyone with the URL. These are *capability URLs*:
  the id is a UUIDv7 (74 random bits, so not enumerable in practice), but the link works for whoever has it.
- Responses carry `X-Content-Type-Options: nosniff`, `Content-Security-Policy: default-src 'none'; sandbox`,
  `Content-Disposition: inline`, `Vary: Cookie` and `Cache-Control` (`public` for public files, `private` otherwise).

## Endpoints

| Method and path | Auth | Purpose |
|---|---|---|
| `PUT /api/v1/users/me/avatar` | yes | Multipart `file`. Replaces the avatar; the previous file is deleted (row and blob). |
| `DELETE /api/v1/users/me/avatar` | yes | Removes the avatar. |
| `POST /api/v1/files` | yes | Multipart `file` + `purpose`. Always created `PRIVATE`. `AVATAR` is refused here. |
| `GET /api/v1/files/{id}` | public/owner | Download, subject to visibility. |
| `DELETE /api/v1/files/{id}` | owner | Delete. |

## Account endpoints added in this phase

- `PUT /api/v1/users/me`: display name and bio (trimmed; a blank bio becomes empty).
- `POST /api/v1/auth/change-password`: needs the current password; signs out every other device and keeps this one
  (new token family). A wrong current password is **400 `INVALID_CURRENT_PASSWORD`**, deliberately not 401: a 401
  makes clients discard the session.
- `DELETE /api/v1/users/me`: body `{ "password" }`. Removes the user, profile, tokens and files (database rows by
  cascade, blobs explicitly) and clears the cookies.

## Known limitations (deliberate, for now)

- **No per-user storage quota.** Only per-file size limits and the rate limit on upload endpoints. A quota belongs
  with the first feature that lets users accumulate many files (Phase 2b).
- **Orphaned blobs are logged, not repaired.** If a blob delete fails after its row is gone, the object stays in
  storage and an error is logged. A periodic reconciliation job is not built yet.
- **Image-only types:** JPEG and PNG (+ PDF attachments). WebP/AVIF/HEIC are not accepted yet.
- **The public user profile page** (`GET /users/{id}`) is not part of this phase; it needs the privacy design from
  Phase 3. Until then only the signed-in user sees their own avatar in the UI.
- Rate limiting is in-memory per instance (see [auth.md](auth.md)).
- S3 mode is tested against MinIO, not against real AWS S3 or R2.
