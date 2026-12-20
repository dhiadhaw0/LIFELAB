import { z } from "zod";

export const TEXT_MAX = 10_000;
export const STEP_TEXT_MAX = 5_000;

const optionalText = (max: number, label: string) =>
  z.string().trim().max(max, `Use at most ${max} characters for ${label}`);

const optionalDate = z.string().refine((v) => v === "" || /^\d{4}-\d{2}-\d{2}$/.test(v), "Use a valid date");

/** An optional amount typed into a text input: "" is allowed; otherwise a non-negative number with at most two decimals. */
const optionalMoney = (label: string) =>
  z
    .string()
    .trim()
    .refine((v) => v === "" || /^\d{1,8}([.,]\d{1,2})?$/.test(v), `${label} must be an amount such as 25 or 24.50`);

export const projectSchema = z
  .object({
    title: z.string().trim().min(1, "Give the project a title").max(200, "Use at most 200 characters"),
    description: optionalText(TEXT_MAX, "the description"),
    category: optionalText(60, "the category"),
    status: z.enum(["PLANNED", "IN_PROGRESS", "PAUSED", "COMPLETED"]),
    difficulty: z.enum(["", "BEGINNER", "INTERMEDIATE", "ADVANCED"]),
    startDate: optionalDate,
    targetDate: optionalDate,
    completedOn: optionalDate,
    estimatedBudget: optionalMoney("Budget"),
    budgetCurrency: z.string().trim().regex(/^[A-Za-z]{3}$/, "Use a 3-letter currency code such as EUR"),
  })
  .refine((v) => !v.startDate || !v.targetDate || v.targetDate >= v.startDate, {
    message: "The expected date cannot be before the start date",
    path: ["targetDate"],
  })
  .refine((v) => !v.startDate || !v.completedOn || v.completedOn >= v.startDate, {
    message: "Completed cannot be before you started",
    path: ["completedOn"],
  });

export type ProjectFormValues = z.infer<typeof projectSchema>;

export const stepSchema = z.object({
  title: z.string().trim().min(1, "Name the step").max(200, "Use at most 200 characters"),
  description: optionalText(STEP_TEXT_MAX, "the details"),
});

export type StepFormValues = z.infer<typeof stepSchema>;

export const materialSchema = z.object({
  kind: z.enum(["MATERIAL", "TOOL"]),
  name: z.string().trim().min(1, "Name the item").max(120, "Use at most 120 characters"),
  quantity: optionalText(60, "the quantity"),
  cost: optionalMoney("Cost"),
});

export type MaterialFormValues = z.infer<typeof materialSchema>;

export const imageSchema = z.object({
  caption: optionalText(200, "the caption"),
  stepId: z.string(),
  finalPhoto: z.boolean(),
});

export type ImageFormValues = z.infer<typeof imageSchema>;

export function blankToUndefined(v: string | undefined): string | undefined {
  const t = v?.trim();
  return t ? t : undefined;
}

/** "24,50" and "24.50" both mean 24.5. */
export function moneyOrUndefined(v: string | undefined): number | undefined {
  const t = v?.trim().replace(",", ".");
  return t ? Number(t) : undefined;
}
