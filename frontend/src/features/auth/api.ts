import { api } from "@/lib/api/client";
import { isApiError } from "@/lib/api/errors";
import type { CurrentUser } from "./types";

export const authApi = {
  register: (body: { email: string; password: string; displayName: string }) => api.post<void>("/auth/register", body),
  verifyEmail: (token: string) => api.post<void>("/auth/verify-email", { token }),
  resendVerification: (email: string) => api.post<void>("/auth/resend-verification", { email }),
  login: (body: { email: string; password: string }) => api.post<CurrentUser>("/auth/login", body),
  logout: () => api.post<void>("/auth/logout"),
  forgotPassword: (email: string) => api.post<void>("/auth/forgot-password", { email }),
  resetPassword: (body: { token: string; newPassword: string }) => api.post<void>("/auth/reset-password", body),
};

/** The signed-in user, or null when there is no valid session (401 is an answer, not an error). */
export async function fetchCurrentUser(): Promise<CurrentUser | null> {
  try {
    return await api.get<CurrentUser>("/users/me");
  } catch (e) {
    if (isApiError(e) && e.status === 401) return null;
    throw e;
  }
}
