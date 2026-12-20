"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { SESSION_KEY } from "@/features/auth/hooks";
import type { CurrentUser } from "@/features/auth/types";
import { settingsApi } from "./api";

/** Profile mutations return the fresh user, which becomes the cached session. */
function useUserMutation<V>(fn: (v: V) => Promise<CurrentUser>) {
  const qc = useQueryClient();
  return useMutation({ mutationFn: fn, onSuccess: (user) => qc.setQueryData(SESSION_KEY, user) });
}

export const useUpdateProfile = () => useUserMutation(settingsApi.updateProfile);
export const useUploadAvatar = () => useUserMutation(settingsApi.uploadAvatar);
export const useRemoveAvatar = () => useUserMutation(() => settingsApi.removeAvatar());

export function useChangePassword() {
  return useMutation({ mutationFn: settingsApi.changePassword });
}

export function useDeleteAccount() {
  const qc = useQueryClient();
  const router = useRouter();
  return useMutation({
    mutationFn: settingsApi.deleteAccount,
    onSuccess: () => {
      qc.clear();
      qc.setQueryData(SESSION_KEY, null);
      router.replace("/login?deleted=1");
    },
  });
}
