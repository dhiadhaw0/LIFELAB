"use client";

import { useMutation } from "@tanstack/react-query";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useEffect, useRef } from "react";
import { FormAlert } from "@/components/common/form-alert";
import { buttonVariants } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { isApiError } from "@/lib/api/errors";
import { cn } from "@/lib/utils";
import { authApi } from "../api";
import { AuthCard } from "./auth-card";

export function VerifyEmail() {
  const token = useSearchParams().get("token");
  const started = useRef(false);
  const mutation = useMutation({ mutationFn: authApi.verifyEmail });

  useEffect(() => {
    // The token is single-use: guard against React StrictMode running this effect twice in development.
    if (token && !started.current) {
      started.current = true;
      mutation.mutate(token);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token]);

  return (
    <AuthCard title="Confirming your e-mail">
      {!token ? (
        <FormAlert>This confirmation link is incomplete. Open the link from your e-mail again.</FormAlert>
      ) : mutation.isSuccess ? (
        <div className="space-y-5">
          <FormAlert tone="success">Your e-mail is confirmed. Your account is ready.</FormAlert>
          <Link href="/login?verified=1" className={cn(buttonVariants(), "h-10 w-full text-sm")}>
            Continue to log in
          </Link>
        </div>
      ) : mutation.isError ? (
        <div className="space-y-5">
          <FormAlert>
            {isApiError(mutation.error) && mutation.error.code === "INVALID_TOKEN"
              ? "This link is invalid or has expired. Log in to request a new confirmation e-mail."
              : "We could not confirm your e-mail. Please try again."}
          </FormAlert>
          <Link href="/login" className={cn(buttonVariants({ variant: "secondary" }), "h-10 w-full text-sm")}>
            Go to log in
          </Link>
        </div>
      ) : (
        <div className="space-y-3" aria-busy="true" aria-label="Confirming">
          <Skeleton className="h-4 w-3/4" />
          <Skeleton className="h-4 w-1/2" />
        </div>
      )}
    </AuthCard>
  );
}
