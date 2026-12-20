import { z } from "zod";

export const TEXT_MAX = 20_000;
export const TIPS_MAX = 5_000;

const optionalText = (max: number, label: string) =>
  z.string().trim().max(max, `Use at most ${max} characters for ${label}`);

const optionalDate = z.string().refine((v) => v === "" || /^\d{4}-\d{2}-\d{2}$/.test(v), "Use a valid date");

/** A coordinate typed into a text input: "" is allowed; otherwise a decimal number ("." or ",") within the given range. */
const coordinate = (label: string, limit: number) =>
  z
    .string()
    .trim()
    .refine((v) => {
      if (v === "") return true;
      if (!/^-?\d{1,3}([.,]\d{1,6})?$/.test(v)) return false;
      return Math.abs(Number(v.replace(",", "."))) <= limit;
    }, `${label} must be a number between -${limit} and ${limit}`);

export const experienceSchema = z
  .object({
    title: z.string().trim().min(1, "Give it a title").max(200, "Use at most 200 characters"),
    kind: z.enum(["PLACE", "ACTIVITY", "TRIP"]),
    status: z.enum(["WISHLIST", "PLANNED", "DONE"]),
    description: optionalText(TEXT_MAX, "the description"),
    tips: optionalText(TIPS_MAX, "your tips"),
    location: optionalText(200, "the location"),
    category: optionalText(60, "the category"),
    latitude: coordinate("Latitude", 90),
    longitude: coordinate("Longitude", 180),
    startDate: optionalDate,
    endDate: optionalDate,
  })
  .refine((v) => (v.latitude === "") === (v.longitude === ""), {
    message: "Give both latitude and longitude, or neither",
    path: ["longitude"],
  })
  .refine((v) => !v.endDate || !!v.startDate, { message: "Add a start date first", path: ["endDate"] })
  .refine((v) => !v.startDate || !v.endDate || v.endDate >= v.startDate, {
    message: "The end cannot be before the start",
    path: ["endDate"],
  });

export type ExperienceFormValues = z.infer<typeof experienceSchema>;

export function blankToUndefined(v: string | undefined): string | undefined {
  const t = v?.trim();
  return t ? t : undefined;
}

/** "48,8566" and "48.8566" both mean 48.8566. */
export function coordinateOrUndefined(v: string | undefined): number | undefined {
  const t = v?.trim().replace(",", ".");
  return t ? Number(t) : undefined;
}
