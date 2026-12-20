"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { MailCheck } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { FormAlert } from "@/components/common/form-alert";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { isApiError } from "@/lib/api/errors";
import { authApi } from "../api";
import { registerSchema, type RegisterValues } from "../schemas";
import { AuthCard } from "./auth-card";

export function RegisterForm() {
  const [sentTo, setSentTo] = useState<string | null>(null);
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<RegisterValues>({ resolver: zodResolver(registerSchema) });

  const mutation = useMutation({
    mutationFn: (v: RegisterValues) =>
      authApi.register({ email: v.email.trim(), password: v.password, displayName: v.displayName.trim() }),
  });

  function onSubmit(values: RegisterValues) {
    setServerError(null);
    mutation.mutate(values, {
      onSuccess: () => setSentTo(values.email.trim()),
      onError: (e) => {
        if (isApiError(e) && e.fieldErrors.length) {
          e.applyToForm((field, err) => setError(field as keyof RegisterValues, err));
        } else {
          setServerError(isApiError(e) ? e.message : "Something went wrong.");
        }
      },
    });
  }

  if (sentTo) {
    return (
      <AuthCard
        title="Check your inbox"
        footer={
          <Link href="/login" className="font-medium text-terracotta underline-offset-4 hover:underline">
            Back to log in
          </Link>
        }
      >
        <div className="flex flex-col items-center gap-4 text-center">
          <span className="grid size-12 place-items-center rounded-full bg-sand text-terracotta">
            <MailCheck className="size-6" aria-hidden />
          </span>
          <p className="text-sm text-muted-foreground">
            If <strong className="text-foreground">{sentTo}</strong> can be used for a new account, we have sent a
            confirmation link to it. It is valid for 24 hours.
          </p>
        </div>
      </AuthCard>
    );
  }

  return (
    <AuthCard
      title="Create your account"
      description="A private place to write, read, make and grow."
      footer={
        <>
          Already have an account?{" "}
          <Link href="/login" className="font-medium text-terracotta underline-offset-4 hover:underline">
            Log in
          </Link>
        </>
      }
    >
      <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-5">
        {serverError && <FormAlert>{serverError}</FormAlert>}
        <TextField label="Name" autoComplete="name" error={errors.displayName?.message} {...register("displayName")} />
        <TextField label="E-mail" type="email" autoComplete="email" error={errors.email?.message} {...register("email")} />
        <TextField
          label="Password"
          type="password"
          autoComplete="new-password"
          hint="At least 10 characters, with a letter and a number or symbol."
          error={errors.password?.message}
          {...register("password")}
        />
        <TextField
          label="Confirm password"
          type="password"
          autoComplete="new-password"
          error={errors.confirmPassword?.message}
          {...register("confirmPassword")}
        />
        <Button type="submit" className="h-10 w-full text-sm" disabled={mutation.isPending}>
          {mutation.isPending ? "Creating account…" : "Create account"}
        </Button>
      </form>
    </AuthCard>
  );
}
