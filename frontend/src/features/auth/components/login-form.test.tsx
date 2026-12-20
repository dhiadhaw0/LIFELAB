import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import type { ReactNode } from "react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError } from "@/lib/api/errors";
import { LoginForm } from "./login-form";

const router = vi.hoisted(() => ({ replace: vi.fn(), push: vi.fn() }));
const search = vi.hoisted(() => ({ value: new URLSearchParams() }));
vi.mock("next/navigation", () => ({
  useRouter: () => router,
  useSearchParams: () => search.value,
}));

const api = vi.hoisted(() => ({
  login: vi.fn(),
  resendVerification: vi.fn(),
  me: vi.fn(),
}));
vi.mock("../api", () => ({
  authApi: { login: api.login, resendVerification: api.resendVerification },
  fetchCurrentUser: api.me,
}));

const user = { id: "1", email: "ada@example.com", displayName: "Ada", emailVerified: true, roles: ["USER"], createdAt: "2026-01-01T00:00:00Z" };

function renderForm(children: ReactNode = <LoginForm />) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(<QueryClientProvider client={client}>{children}</QueryClientProvider>);
}

describe("LoginForm", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    search.value = new URLSearchParams();
    api.me.mockResolvedValue(null);
  });

  it("validates before calling the server", async () => {
    renderForm();
    await userEvent.click(screen.getByRole("button", { name: "Log in" }));
    expect(await screen.findByText("Enter your e-mail address")).toBeInTheDocument();
    expect(screen.getByText("Enter your password")).toBeInTheDocument();
    expect(api.login).not.toHaveBeenCalled();
  });

  it("logs in and goes to the requested page", async () => {
    search.value = new URLSearchParams("next=/write");
    api.login.mockResolvedValue(user);
    renderForm();

    await userEvent.type(screen.getByLabelText("E-mail"), "ada@example.com");
    await userEvent.type(screen.getByLabelText("Password"), "correct-horse-9");
    await userEvent.click(screen.getByRole("button", { name: "Log in" }));

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/write"));
    expect(api.login.mock.calls[0][0]).toEqual({ email: "ada@example.com", password: "correct-horse-9" });
  });

  it("ignores an unsafe next parameter", async () => {
    search.value = new URLSearchParams("next=https://evil.example");
    api.login.mockResolvedValue(user);
    renderForm();

    await userEvent.type(screen.getByLabelText("E-mail"), "ada@example.com");
    await userEvent.type(screen.getByLabelText("Password"), "correct-horse-9");
    await userEvent.click(screen.getByRole("button", { name: "Log in" }));

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/dashboard"));
  });

  it("shows the server message for bad credentials without leaving the page", async () => {
    api.login.mockRejectedValue(new ApiError({ status: 401, code: "INVALID_CREDENTIALS", message: "Invalid email or password" }));
    renderForm();

    await userEvent.type(screen.getByLabelText("E-mail"), "ada@example.com");
    await userEvent.type(screen.getByLabelText("Password"), "wrong-password-1");
    await userEvent.click(screen.getByRole("button", { name: "Log in" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("Invalid email or password");
    expect(router.replace).not.toHaveBeenCalled();
  });

  it("offers to resend the confirmation e-mail when the address is unverified", async () => {
    api.login.mockRejectedValue(new ApiError({ status: 403, code: "EMAIL_NOT_VERIFIED", message: "Please verify your e-mail address first" }));
    api.resendVerification.mockResolvedValue(undefined);
    renderForm();

    await userEvent.type(screen.getByLabelText("E-mail"), "ada@example.com");
    await userEvent.type(screen.getByLabelText("Password"), "correct-horse-9");
    await userEvent.click(screen.getByRole("button", { name: "Log in" }));
    await userEvent.click(await screen.findByRole("button", { name: "Resend confirmation e-mail" }));

    expect(api.resendVerification).toHaveBeenCalledWith("ada@example.com");
    expect(await screen.findByRole("alert")).toHaveTextContent("We sent you a new link.");
  });
});
