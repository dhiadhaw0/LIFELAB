"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { FormAlert } from "@/components/common/form-alert";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { isApiError } from "@/lib/api/errors";
import { authApi } from "../api";
import { resetPasswordSchema, type ResetPasswordValues } from "../schemas";
import { AuthCard } from "./auth-card";

export function ResetPasswordForm() {
  const router = useRouter();
  const token = useSearchParams().get("token");
  const [serverError, setServerError] = useState<{ code: string; message: string } | null>(null);
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<ResetPasswordValues>({ resolver: zodResolver(resetPasswordSchema) });
  const mutation = useMutation({
    mutationFn: (v: ResetPasswordValues) => authApi.resetPassword({ token: token ?? "", newPassword: v.newPassword }),
  });

  if (!token) {
    return (
      <AuthCard title="Link not valid">
        <FormAlert>
          This reset link is incomplete.{" "}
          <Link href="/forgot-password" className="font-medium underline underline-offset-4">
            Request a new one
          </Link>
          .
        </FormAlert>
      </AuthCard>
    );
  }

  return (
    <AuthCard title="Choose a new password" description="You will be signed out on all your devices.">
      <form
        noValidate
        className="space-y-5"
        onSubmit={handleSubmit((values) => {
          setServerError(null);
          mutation.mutate(values, {
            onSuccess: () => router.replace("/login?reset=1"),
            onError: (e) => {
              if (isApiError(e) && e.fieldErrors.length) {
                e.applyToForm((field, err) => setError(field as keyof ResetPasswordValues, err));
              } else {
                setServerError(isApiError(e) ? { code: e.code, message: e.message } : { code: "UNKNOWN", message: "Something went wrong." });
              }
            },
          });
        })}
      >
        {serverError && (
          <FormAlert>
            {serverError.message}
            {serverError.code === "INVALID_TOKEN" && (
              <>
                {" "}
                <Link href="/forgot-password" className="font-medium underline underline-offset-4">
                  Request a new link
                </Link>
                .
              </>
            )}
          </FormAlert>
        )}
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
        <Button type="submit" className="h-10 w-full text-sm" disabled={mutation.isPending}>
          {mutation.isPending ? "Saving…" : "Update password"}
        </Button>
      </form>
    </AuthCard>
  );
}
