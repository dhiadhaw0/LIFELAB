"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { authApi, fetchCurrentUser } from "./api";

export const SESSION_KEY = ["session"] as const;

/** `data` is the user, `null` when signed out, `undefined` while loading. */
export function useSession() {
  return useQuery({ queryKey: SESSION_KEY, queryFn: fetchCurrentUser, staleTime: 60_000, retry: false });
}

export function useLogin() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: authApi.login,
    onSuccess: (user) => qc.setQueryData(SESSION_KEY, user),
  });
}

export function useLogout() {
  const qc = useQueryClient();
  const router = useRouter();
  return useMutation({
    mutationFn: authApi.logout,
    onSettled: () => {
      // Drop every cached private resource, not just the session.
      qc.clear();
      qc.setQueryData(SESSION_KEY, null);
      router.replace("/login");
    },
  });
}
