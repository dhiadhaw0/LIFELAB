"use client";

import { usePathname, useRouter } from "next/navigation";
import { useEffect, type ReactNode } from "react";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { useSession } from "../hooks";

/**
 * UX guard only. The backend authorises every request independently; this just keeps signed-out
 * visitors from seeing an empty shell and sends them to the login page with a return path.
 */
export function AuthGuard({ children }: { children: ReactNode }) {
  const { data: user, isPending, isError, refetch } = useSession();
  const router = useRouter();
  const pathname = usePathname();

  useEffect(() => {
    if (!isPending && !isError && !user) {
      router.replace(`/login?next=${encodeURIComponent(pathname)}`);
    }
  }, [isPending, isError, user, router, pathname]);

  if (isError) {
    return (
      <div className="grid min-h-dvh place-items-center px-6 text-center">
        <div className="max-w-sm space-y-4">
          <h1 className="font-heading text-2xl font-semibold">We could not reach LIFELAB</h1>
          <p className="text-sm text-muted-foreground">Check your connection and try again.</p>
          <Button onClick={() => refetch()}>Try again</Button>
        </div>
      </div>
    );
  }

  if (isPending || !user) {
    return (
      <div className="flex min-h-dvh" aria-busy="true" aria-label="Loading your workspace">
        <Skeleton className="hidden w-64 rounded-none lg:block" />
        <div className="flex-1 space-y-6 p-10">
          <Skeleton className="h-10 w-2/3" />
          <Skeleton className="h-5 w-1/3" />
          <Skeleton className="h-40 w-full rounded-3xl" />
        </div>
      </div>
    );
  }

  return <>{children}</>;
}
