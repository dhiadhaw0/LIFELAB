"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { FormAlert } from "@/components/common/form-alert";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { isApiError } from "@/lib/api/errors";
import { useChangePassword } from "../hooks";
import { changePasswordSchema, type ChangePasswordValues } from "../schemas";

export function PasswordForm() {
  const change = useChangePassword();
  const [done, setDone] = useState(false);
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    setError,
    reset,
    formState: { errors },
  } = useForm<ChangePasswordValues>({ resolver: zodResolver(changePasswordSchema) });

  function onSubmit({ currentPassword, newPassword }: ChangePasswordValues) {
    setDone(false);
    setServerError(null);
    change.mutate(
      { currentPassword, newPassword },
      {
        onSuccess: () => {
          reset();
          setDone(true);
        },
        onError: (e) => {
          if (isApiError(e) && e.code === "INVALID_CURRENT_PASSWORD") {
            setError("currentPassword", { message: "That is not your current password" });
          } else if (isApiError(e) && e.fieldErrors.length) {
            e.applyToForm((field, err) => setError(field as keyof ChangePasswordValues, err));
          } else {
            setServerError(isApiError(e) ? e.message : "Could not change your password.");
          }
        },
      },
    );
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-5">
      {serverError && <FormAlert>{serverError}</FormAlert>}
      {done && <FormAlert tone="success">Password updated. Your other devices have been signed out.</FormAlert>}
      <TextField
        label="Current password"
        type="password"
        autoComplete="current-password"
        error={errors.currentPassword?.message}
        {...register("currentPassword")}
      />
      <TextField
        label="New password"
        type="password"
        autoComplete="new-password"
        hint="At least 10 characters, with a letter and a number or symbol."
        error={errors.newPassword?.message}
        {...register("newPassword")}
      />
      <TextField
        label="Confirm new password"
        type="password"
        autoComplete="new-password"
        error={errors.confirmPassword?.message}
        {...register("confirmPassword")}
      />
      <Button type="submit" disabled={change.isPending}>
        {change.isPending ? "Updating…" : "Change password"}
      </Button>
    </form>
  );
}
