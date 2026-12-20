import { z } from "zod";

/**
 * Client-side mirror of the backend password policy, for instant feedback only.
 * The server is the authority and re-validates everything.
 */
export const passwordSchema = z
  .string()
  .min(10, "Use at least 10 characters")
  .refine((v) => new TextEncoder().encode(v).length <= 72, "Use at most 72 characters")
  .refine((v) => /\p{L}/u.test(v) && /[^\p{L}\s]/u.test(v), "Include a letter and a number or symbol");

const emailSchema = z.string().trim().min(1, "Enter your e-mail address").pipe(z.email("Enter a valid e-mail address"));

export const loginSchema = z.object({
  email: emailSchema,
  password: z.string().min(1, "Enter your password"),
});

export const registerSchema = z
  .object({
    displayName: z.string().trim().min(2, "Use at least 2 characters").max(80, "Use at most 80 characters"),
    email: emailSchema,
    password: passwordSchema,
    confirmPassword: z.string(),
  })
  .refine((v) => v.password === v.confirmPassword, {
    message: "Passwords do not match",
    path: ["confirmPassword"],
  });

export const forgotPasswordSchema = z.object({ email: emailSchema });

export const resetPasswordSchema = z
  .object({ newPassword: passwordSchema, confirmPassword: z.string() })
  .refine((v) => v.newPassword === v.confirmPassword, {
    message: "Passwords do not match",
    path: ["confirmPassword"],
  });

export type LoginValues = z.infer<typeof loginSchema>;
export type RegisterValues = z.infer<typeof registerSchema>;
export type ForgotPasswordValues = z.infer<typeof forgotPasswordSchema>;
export type ResetPasswordValues = z.infer<typeof resetPasswordSchema>;
