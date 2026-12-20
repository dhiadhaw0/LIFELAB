"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { FormAlert } from "@/components/common/form-alert";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { isApiError } from "@/lib/api/errors";
import { authApi } from "../api";
import { useLogin, useSession } from "../hooks";
import { safeNextPath } from "../navigation";
import { loginSchema, type LoginValues } from "../schemas";
import { AuthCard } from "./auth-card";

export function LoginForm() {
  const router = useRouter();
  const params = useSearchParams();
  const next = safeNextPath(params.get("next"));
  const session = useSession();
  const login = useLogin();
  const [serverError, setServerError] = useState<{ code: string; message: string } | null>(null);
  const [resent, setResent] = useState(false);

  const {
    register,
    handleSubmit,
    getValues,
    formState: { errors },
  } = useForm<LoginValues>({ resolver: zodResolver(loginSchema) });

  // Already signed in: nothing to do here.
  useEffect(() => {
    if (session.data) router.replace(next);
  }, [session.data, router, next]);

  function onSubmit(values: LoginValues) {
    setServerError(null);
    setResent(false);
    login.mutate(values, {
      onSuccess: () => router.replace(next),
      onError: (e) =>
        setServerError(
          isApiError(e) ? { code: e.code, message: e.message } : { code: "UNKNOWN", message: "Something went wrong." },
        ),
    });
  }

  async function resend() {
    await authApi.resendVerification(getValues("email")).catch(() => undefined);
    setResent(true);
  }

  return (
    <AuthCard
      title="Welcome back"
      description="Log in to continue your journey."
      footer={
        <>
          New to LIFELAB?{" "}
          <Link href="/register" className="font-medium text-terracotta underline-offset-4 hover:underline">
            Create an account
          </Link>
        </>
      }
    >
      <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-5">
        {params.get("expired") && !serverError && <FormAlert>Your session ended. Please log in again.</FormAlert>}
        {params.get("verified") && !serverError && <FormAlert tone="success">E-mail confirmed. You can log in now.</FormAlert>}
        {params.get("deleted") && !serverError && <FormAlert tone="success">Your account has been deleted.</FormAlert>}
        {params.get("reset") && !serverError && <FormAlert tone="success">Password updated. Log in with your new password.</FormAlert>}
        {serverError && (
          <FormAlert>
            {serverError.message}
            {serverError.code === "EMAIL_NOT_VERIFIED" && (
              <>
                {" "}
                {resent ? (
                  "We sent you a new link."
                ) : (
                  <button type="button" onClick={resend} className="font-medium underline underline-offset-4">
                    Resend confirmation e-mail
                  </button>
                )}
              </>
            )}
          </FormAlert>
        )}
        <TextField label="E-mail" type="email" autoComplete="email" error={errors.email?.message} {...register("email")} />
        <TextField
          label="Password"
          type="password"
          autoComplete="current-password"
          error={errors.password?.message}
          {...register("password")}
        />
        <div className="text-right text-sm">
          <Link href="/forgot-password" className="text-muted-foreground underline-offset-4 hover:underline">
            Forgot your password?
          </Link>
        </div>
        <Button type="submit" className="h-10 w-full text-sm" disabled={login.isPending}>
          {login.isPending ? "Logging in…" : "Log in"}
        </Button>
      </form>
    </AuthCard>
  );
}
