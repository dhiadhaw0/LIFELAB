import { validateImageFile } from "@/lib/image-file";

/** Mirrors the server limit (5 MB, JPEG/PNG). */
export const AVATAR_MAX_BYTES = 5 * 1024 * 1024;

/** Returns a human-readable problem with the chosen file, or null when it looks acceptable. */
export function validateAvatarFile(file: Pick<File, "type" | "size">): string | null {
  return validateImageFile(file, AVATAR_MAX_BYTES);
}
