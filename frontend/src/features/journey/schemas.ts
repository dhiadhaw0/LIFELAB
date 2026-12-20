import { z } from "zod";

export const momentSchema = z.object({
  title: z.string().trim().min(1, "Give the moment a name").max(200, "Use at most 200 characters"),
  note: z.string().trim().max(2000, "Use at most 2000 characters"),
  date: z.string().refine((v) => /^\d{4}-\d{2}-\d{2}$/.test(v), "Choose a date"),
});

export type MomentFormValues = z.infer<typeof momentSchema>;
