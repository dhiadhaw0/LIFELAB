"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { TriangleAlert } from "lucide-react";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { FormAlert } from "@/components/common/form-alert";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { isApiError } from "@/lib/api/errors";
import { useDeleteAccount } from "../hooks";
import { deleteAccountSchema, type DeleteAccountValues } from "../schemas";

export function DeleteAccount() {
  const remove = useDeleteAccount();
  const [confirming, setConfirming] = useState(false);
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    setError,
    reset,
    formState: { errors },
  } = useForm<DeleteAccountValues>({ resolver: zodResolver(deleteAccountSchema) });

  function onSubmit({ password }: DeleteAccountValues) {
    setServerError(null);
    remove.mutate(password, {
      onError: (e) => {
        if (isApiError(e) && e.code === "INVALID_CURRENT_PASSWORD") {
          setError("password", { message: "That is not your password" });
        } else {
          setServerError(isApiError(e) ? e.message : "Could not delete your account.");
        }
      },
    });
  }

  if (!confirming) {
    return (
      <div className="space-y-4">
        <p className="text-sm text-muted-foreground">
          Permanently delete your account and everything you have stored in LIFELAB, including your photo. This cannot be
          undone.
        </p>
        <Button type="button" variant="destructive" onClick={() => setConfirming(true)}>
          Delete my account…
        </Button>
      </div>
    );
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-4" aria-label="Confirm account deletion">
      <div className="flex gap-2.5 text-sm font-medium text-destructive">
        <TriangleAlert className="mt-0.5 size-4 shrink-0" aria-hidden />
        This will permanently erase your account and all of your data.
      </div>
      {serverError && <FormAlert>{serverError}</FormAlert>}
      <TextField
        label="Confirm with your password"
        type="password"
        autoComplete="current-password"
        error={errors.password?.message}
        {...register("password")}
      />
      <div className="flex flex-wrap gap-2">
        <Button type="submit" variant="destructive" disabled={remove.isPending}>
          {remove.isPending ? "Deleting…" : "Permanently delete account"}
        </Button>
        <Button
          type="button"
          variant="ghost"
          disabled={remove.isPending}
          onClick={() => {
            setConfirming(false);
            setServerError(null);
            reset();
          }}
        >
          Cancel
        </Button>
      </div>
    </form>
  );
}
