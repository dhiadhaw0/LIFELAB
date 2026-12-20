import { z } from "zod";

export const COMMENT_MAX = 1000;
export const REPORT_DETAILS_MAX = 500;

export const commentSchema = z.object({
  body: z.string().trim().min(1, "Write something first").max(COMMENT_MAX, `Use at most ${COMMENT_MAX} characters`),
});
export type CommentValues = z.infer<typeof commentSchema>;

export const reportSchema = z.object({
  reason: z.enum(["SPAM", "HARASSMENT", "INAPPROPRIATE", "OTHER"], { message: "Choose a reason" }),
  details: z.string().trim().max(REPORT_DETAILS_MAX, `Use at most ${REPORT_DETAILS_MAX} characters`),
});
export type ReportValues = z.infer<typeof reportSchema>;
