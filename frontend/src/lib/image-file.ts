/** Client-side pre-check for image uploads. Fast feedback only: the server re-checks the actual bytes. */
export const IMAGE_TYPES = ["image/jpeg", "image/png"] as const;

export function validateImageFile(file: Pick<File, "type" | "size">, maxBytes: number): string | null {
  if (!(IMAGE_TYPES as readonly string[]).includes(file.type)) return "Choose a JPEG or PNG image.";
  if (file.size === 0) return "That file is empty.";
  if (file.size > maxBytes) return `That image is larger than ${Math.round(maxBytes / (1024 * 1024))} MB.`;
  return null;
}
