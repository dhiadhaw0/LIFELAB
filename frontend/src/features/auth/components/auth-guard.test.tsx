import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError } from "@/lib/api/errors";
import { AuthGuard } from "./auth-guard";

const router = vi.hoisted(() => ({ replace: vi.fn() }));
vi.mock("next/navigation", () => ({ useRouter: () => router, usePathname: () => "/write" }));

const api = vi.hoisted(() => ({ me: vi.fn() }));
vi.mock("../api", () => ({ authApi: {}, fetchCurrentUser: api.me }));

function renderGuard() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <AuthGuard>
        <p>private content</p>
      </AuthGuard>
    </QueryClientProvider>,
  );
}

describe("AuthGuard", () => {
  beforeEach(() => vi.clearAllMocks());

  it("renders children for a signed-in user", async () => {
    api.me.mockResolvedValue({ id: "1", email: "a@b.co", displayName: "Ada", emailVerified: true, roles: ["USER"] });
    renderGuard();
    expect(await screen.findByText("private content")).toBeInTheDocument();
    expect(router.replace).not.toHaveBeenCalled();
  });

  it("never shows private content and redirects to login with a return path when signed out", async () => {
    api.me.mockResolvedValue(null);
    renderGuard();
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/login?next=%2Fwrite"));
    expect(screen.queryByText("private content")).not.toBeInTheDocument();
  });

  it("shows a retry state, not a redirect, when the server is unreachable", async () => {
    api.me.mockRejectedValue(new ApiError({ status: 0, code: "NETWORK_ERROR", message: "offline" }));
    renderGuard();
    expect(await screen.findByRole("button", { name: "Try again" })).toBeInTheDocument();
    expect(router.replace).not.toHaveBeenCalled();
  });
});
