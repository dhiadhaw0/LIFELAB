import { api } from "@/lib/api/client";
import type { CurrentUser } from "@/features/auth/types";

export const settingsApi = {
  updateProfile: (body: { displayName: string; bio: string }) => api.put<CurrentUser>("/users/me", body),
  uploadAvatar: (file: File) => {
    const form = new FormData();
    form.append("file", file);
    return api.put<CurrentUser>("/users/me/avatar", form);
  },
  removeAvatar: () => api.delete<CurrentUser>("/users/me/avatar"),
  changePassword: (body: { currentPassword: string; newPassword: string }) =>
    api.post<void>("/auth/change-password", body),
  deleteAccount: (password: string) => api.delete<void>("/users/me", { password }),
};
