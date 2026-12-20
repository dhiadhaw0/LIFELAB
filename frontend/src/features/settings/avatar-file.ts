/** Mirrors the server limits (5 MB, JPEG/PNG). The server re-checks the real bytes; this is for fast feedback. */
export const AVATAR_MAX_BYTES = 5 * 1024 * 1024;
export const AVATAR_TYPES = ["image/jpeg", "image/png"] as const;

/** Returns a human-readable problem with the chosen file, or null when it looks acceptable. */
export function validateAvatarFile(file: Pick<File, "type" | "size">): string | null {
  if (!(AVATAR_TYPES as readonly string[]).includes(file.type)) return "Choose a JPEG or PNG image.";
  if (file.size === 0) return "That file is empty.";
  if (file.size > AVATAR_MAX_BYTES) return "That image is larger than 5 MB.";
  return null;
}
