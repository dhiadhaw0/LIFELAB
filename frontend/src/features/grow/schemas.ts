import { z } from "zod";

export const TEXT_MAX = 20_000;

const optionalText = (max: number, label: string) =>
  z.string().trim().max(max, `Use at most ${max} characters for ${label}`);

const optionalDate = z.string().refine((v) => v === "" || /^\d{4}-\d{2}-\d{2}$/.test(v), "Use a valid date");

export const goalSchema = z.object({
  title: z.string().trim().min(1, "Give your goal a name").max(200, "Use at most 200 characters"),
  description: optionalText(5_000, "the description"),
  category: optionalText(60, "the category"),
  targetDate: optionalDate,
});

export type GoalFormValues = z.infer<typeof goalSchema>;

export const milestoneSchema = z.object({
  title: z.string().trim().min(1, "Name the step").max(200, "Use at most 200 characters"),
});

export const objectiveSchema = z.object({
  title: z.string().trim().min(1, "Write the objective").max(200, "Use at most 200 characters"),
});

export const habitSchema = z.object({
  name: z.string().trim().min(1, "Name the habit").max(120, "Use at most 120 characters"),
  description: optionalText(500, "the description"),
  targetPerWeek: z.number().int().min(1, "Choose between 1 and 7 days").max(7, "Choose between 1 and 7 days"),
});

export type HabitFormValues = z.infer<typeof habitSchema>;

export const journalSchema = z
  .object({
    kind: z.enum(["REFLECTION", "GRATITUDE", "ACHIEVEMENT", "ACTIVITY"]),
    title: optionalText(200, "the title"),
    content: z.string().trim().min(1, "Write a few words first").max(TEXT_MAX, `Use at most ${TEXT_MAX} characters`),
    entryDate: z.string().refine((v) => /^\d{4}-\d{2}-\d{2}$/.test(v), "Choose a date"),
    minutes: z
      .string()
      .trim()
      .refine((v) => v === "" || (/^\d{1,4}$/.test(v) && Number(v) >= 1 && Number(v) <= 1440), "Enter minutes between 1 and 1440"),
  });

export type JournalFormValues = z.infer<typeof journalSchema>;

export const moodSchema = z.object({
  mood: z.number().int().min(1, "Choose how the day feels").max(5),
  energy: z.number().int().min(1).max(5).optional(),
  note: optionalText(2_000, "the note"),
});

export function blankToUndefined(v: string | undefined): string | undefined {
  const t = v?.trim();
  return t ? t : undefined;
}

export function minutesOrUndefined(v: string | undefined): number | undefined {
  const t = v?.trim();
  return t ? Number(t) : undefined;
}
