import { z } from "zod";
import { passwordSchema } from "@/features/auth/schemas";

export const BIO_MAX = 500;

export const profileSchema = z.object({
  displayName: z.string().trim().min(2, "Use at least 2 characters").max(80, "Use at most 80 characters"),
  bio: z.string().max(BIO_MAX, `Use at most ${BIO_MAX} characters`),
});

export const changePasswordSchema = z
  .object({
    currentPassword: z.string().min(1, "Enter your current password"),
    newPassword: passwordSchema,
    confirmPassword: z.string(),
  })
  .refine((v) => v.newPassword === v.confirmPassword, {
    message: "Passwords do not match",
    path: ["confirmPassword"],
  })
  .refine((v) => v.newPassword !== v.currentPassword, {
    message: "Choose a password you have not used just now",
    path: ["newPassword"],
  });

export const deleteAccountSchema = z.object({ password: z.string().min(1, "Enter your password to confirm") });

export type ProfileValues = z.infer<typeof profileSchema>;
export type ChangePasswordValues = z.infer<typeof changePasswordSchema>;
export type DeleteAccountValues = z.infer<typeof deleteAccountSchema>;
