import { z } from "zod";

export const REVIEW_MAX = 10_000;
export const NOTE_MAX = 5000;

/** A blank optional text field means "not set". */
const optionalText = (max: number, label: string) =>
  z.string().trim().max(max, `Use at most ${max} characters for ${label}`);

/** An optional whole number typed into a text input: "" is allowed, anything else must be a positive integer. */
const optionalInt = (label: string, max: number) =>
  z
    .string()
    .trim()
    .refine((v) => v === "" || /^\d+$/.test(v), `${label} must be a whole number`)
    .refine((v) => v === "" || (Number(v) >= 1 && Number(v) <= max), `${label} must be between 1 and ${max.toLocaleString("en")}`);

const optionalDate = z.string().refine((v) => v === "" || /^\d{4}-\d{2}-\d{2}$/.test(v), "Use a valid date");

export const bookSchema = z
  .object({
    title: z.string().trim().min(1, "Give the book a title").max(200, "Use at most 200 characters"),
    author: optionalText(200, "the author"),
    category: optionalText(60, "the category"),
    totalPages: optionalInt("Pages", 100_000),
    status: z.enum(["PLANNED", "READING", "COMPLETED"]),
    startedOn: optionalDate,
    finishedOn: optionalDate,
  })
  .refine((v) => !v.startedOn || !v.finishedOn || v.finishedOn >= v.startedOn, {
    message: "Finished cannot be before you started",
    path: ["finishedOn"],
  });

export type BookFormValues = z.infer<typeof bookSchema>;

export const linkSchema = z.object({
  url: z
    .string()
    .trim()
    .min(1, "Paste a link")
    .max(2048, "That link is too long")
    .refine((v) => {
      try {
        const u = new URL(v);
        return (u.protocol === "http:" || u.protocol === "https:") && u.hostname !== "" && !u.username && !u.password;
      } catch {
        return false;
      }
    }, "Enter a full web address starting with http:// or https://"),
  title: optionalText(200, "the title"),
  note: optionalText(1000, "the note"),
});

export type LinkFormValues = z.infer<typeof linkSchema>;

export const listSchema = z.object({
  name: z.string().trim().min(1, "Give the list a name").max(100, "Use at most 100 characters"),
  description: optionalText(500, "the description"),
});

export type ListFormValues = z.infer<typeof listSchema>;

export const noteSchema = z.object({
  type: z.enum(["NOTE", "QUOTE"]),
  content: z.string().trim().min(1, "Write something first").max(NOTE_MAX, `Use at most ${NOTE_MAX} characters`),
  page: optionalInt("Page", 100_000),
});

export type NoteFormValues = z.infer<typeof noteSchema>;

/** "" → undefined, so optional fields are omitted from the request body. */
export function blankToUndefined(v: string | undefined): string | undefined {
  const t = v?.trim();
  return t ? t : undefined;
}

export function intOrUndefined(v: string | undefined): number | undefined {
  const t = v?.trim();
  return t ? Number(t) : undefined;
}
