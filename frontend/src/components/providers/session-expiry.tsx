"use client";

import { useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { SESSION_KEY } from "@/features/auth/hooks";
import { isPublicPath } from "@/features/auth/navigation";
import { setSessionExpiredHandler } from "@/lib/api/client";

/** When a refresh fails mid-session, forget the user and send them to log in again. */
export function SessionExpiry() {
  const qc = useQueryClient();
  const router = useRouter();

  useEffect(() => {
    setSessionExpiredHandler(() => {
      qc.setQueryData(SESSION_KEY, null);
      const path = window.location.pathname;
      if (!isPublicPath(path)) {
        router.replace(`/login?expired=1&next=${encodeURIComponent(path)}`);
      }
    });
    return () => setSessionExpiredHandler(null);
  }, [qc, router]);

  return null;
}
