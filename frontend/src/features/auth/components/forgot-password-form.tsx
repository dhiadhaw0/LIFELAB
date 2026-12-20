"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import Link from "next/link";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { FormAlert } from "@/components/common/form-alert";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { isApiError } from "@/lib/api/errors";
import { authApi } from "../api";
import { forgotPasswordSchema, type ForgotPasswordValues } from "../schemas";
import { AuthCard } from "./auth-card";

export function ForgotPasswordForm() {
  const [done, setDone] = useState(false);
  const [serverError, setServerError] = useState<string | null>(null);
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<ForgotPasswordValues>({ resolver: zodResolver(forgotPasswordSchema) });
  const mutation = useMutation({ mutationFn: (v: ForgotPasswordValues) => authApi.forgotPassword(v.email.trim()) });

  return (
    <AuthCard
      title="Reset your password"
      description="Enter your e-mail and we will send you a link to choose a new password."
      footer={
        <Link href="/login" className="font-medium text-terracotta underline-offset-4 hover:underline">
          Back to log in
        </Link>
      }
    >
      {done ? (
        <FormAlert tone="success">
          If an account exists for that address, a reset link is on its way. It is valid for one hour.
        </FormAlert>
      ) : (
        <form
          noValidate
          className="space-y-5"
          onSubmit={handleSubmit((values) => {
            setServerError(null);
            mutation.mutate(values, {
              onSuccess: () => setDone(true),
              onError: (e) => setServerError(isApiError(e) ? e.message : "Something went wrong."),
            });
          })}
        >
          {serverError && <FormAlert>{serverError}</FormAlert>}
          <TextField label="E-mail" type="email" autoComplete="email" error={errors.email?.message} {...register("email")} />
          <Button type="submit" className="h-10 w-full text-sm" disabled={mutation.isPending}>
            {mutation.isPending ? "Sending…" : "Send reset link"}
          </Button>
        </form>
      )}
    </AuthCard>
  );
}
