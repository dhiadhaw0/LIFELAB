import { z } from "zod";

const AREAS = ["", "WRITE", "READ", "CREATE", "EXPLORE", "GROW"] as const;

export const ideaSchema = z.object({
  title: z.string().trim().min(1, "Give your idea a name").max(200, "Use at most 200 characters"),
  note: z.string().trim().max(5000, "Use at most 5000 characters"),
  area: z.enum(AREAS),
});
export type IdeaFormValues = z.infer<typeof ideaSchema>;

export const challengeSchema = z.object({
  title: z.string().trim().min(1, "Name the challenge").max(200, "Use at most 200 characters"),
  description: z.string().trim().max(2000, "Use at most 2000 characters"),
  area: z.enum(AREAS),
  totalDays: z
    .string()
    .trim()
    .refine((v) => /^\d{1,2}$/.test(v) && Number(v) >= 3 && Number(v) <= 60, "Choose between 3 and 60 days"),
});
export type ChallengeFormValues = z.infer<typeof challengeSchema>;
