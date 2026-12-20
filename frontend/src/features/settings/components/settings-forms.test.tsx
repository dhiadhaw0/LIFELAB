import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import type { ReactNode } from "react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import type { CurrentUser } from "@/features/auth/types";
import { ApiError } from "@/lib/api/errors";
import { AvatarUploader } from "./avatar-uploader";
import { DeleteAccount } from "./delete-account";
import { PasswordForm } from "./password-form";
import { ProfileForm } from "./profile-form";

const router = vi.hoisted(() => ({ replace: vi.fn(), push: vi.fn() }));
vi.mock("next/navigation", () => ({ useRouter: () => router }));

const api = vi.hoisted(() => ({
  updateProfile: vi.fn(),
  uploadAvatar: vi.fn(),
  removeAvatar: vi.fn(),
  changePassword: vi.fn(),
  deleteAccount: vi.fn(),
}));
vi.mock("../api", () => ({ settingsApi: api }));

const user: CurrentUser = {
  id: "1",
  email: "ada@example.com",
  displayName: "Ada",
  bio: "Mathematician",
  publicProfile: false,
  emailVerified: true,
  roles: ["USER"],
  createdAt: "2026-01-01T00:00:00Z",
};

function renderWith(ui: ReactNode) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } });
  return render(<QueryClientProvider client={client}>{ui}</QueryClientProvider>);
}

const apiError = (code: string, message = "nope", status = 400) => new ApiError({ status, code, message });

beforeEach(() => vi.clearAllMocks());

describe("ProfileForm", () => {
  it("starts clean, saves changes and confirms", async () => {
    api.updateProfile.mockResolvedValue({ ...user, displayName: "Ada L." });
    renderWith(<ProfileForm user={user} />);

    const save = screen.getByRole("button", { name: "Save profile" });
    expect(save).toBeDisabled(); // nothing to save yet

    const name = screen.getByLabelText("Display name");
    await userEvent.clear(name);
    await userEvent.type(name, "Ada L.");
    await userEvent.click(save);

    await waitFor(() => expect(api.updateProfile).toHaveBeenCalled());
    expect(api.updateProfile.mock.calls[0][0]).toEqual({ displayName: "Ada L.", bio: "Mathematician" });
    expect(await screen.findByText("Profile saved.")).toBeInTheDocument();
  });

  it("validates before calling the server", async () => {
    renderWith(<ProfileForm user={user} />);
    const name = screen.getByLabelText("Display name");
    await userEvent.clear(name);
    await userEvent.type(name, "A");
    await userEvent.click(screen.getByRole("button", { name: "Save profile" }));
    expect(await screen.findByText("Use at least 2 characters")).toBeInTheDocument();
    expect(api.updateProfile).not.toHaveBeenCalled();
  });

  it("shows the server's message when saving fails", async () => {
    api.updateProfile.mockRejectedValue(apiError("INTERNAL_ERROR", "Something broke", 500));
    renderWith(<ProfileForm user={user} />);
    await userEvent.type(screen.getByLabelText("Display name"), "x");
    await userEvent.click(screen.getByRole("button", { name: "Save profile" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("Something broke");
  });
});

describe("PasswordForm", () => {
  async function fill(current: string, next: string, confirm = next) {
    await userEvent.type(screen.getByLabelText("Current password"), current);
    await userEvent.type(screen.getByLabelText("New password"), next);
    await userEvent.type(screen.getByLabelText("Confirm new password"), confirm);
    await userEvent.click(screen.getByRole("button", { name: "Change password" }));
  }

  it("sends only current and new password, then clears the form", async () => {
    api.changePassword.mockResolvedValue(undefined);
    renderWith(<PasswordForm />);
    await fill("old-password-1", "new-password-2");

    expect(await screen.findByText(/Password updated/)).toBeInTheDocument();
    expect(api.changePassword.mock.calls[0][0]).toEqual({ currentPassword: "old-password-1", newPassword: "new-password-2" });
    expect(screen.getByLabelText("Current password")).toHaveValue("");
  });

  it("points at the current-password field when it is wrong", async () => {
    api.changePassword.mockRejectedValue(apiError("INVALID_CURRENT_PASSWORD"));
    renderWith(<PasswordForm />);
    await fill("wrong-password-1", "new-password-2");
    expect(await screen.findByText("That is not your current password")).toBeInTheDocument();
    expect(screen.getByLabelText("Current password")).toHaveAttribute("aria-invalid", "true");
  });

  it("does not call the server when the confirmation differs", async () => {
    renderWith(<PasswordForm />);
    await fill("old-password-1", "new-password-2", "new-password-3");
    expect(await screen.findByText("Passwords do not match")).toBeInTheDocument();
    expect(api.changePassword).not.toHaveBeenCalled();
  });
});

describe("DeleteAccount", () => {
  it("needs a deliberate second step and the password", async () => {
    renderWith(<DeleteAccount />);
    expect(screen.queryByLabelText("Confirm with your password")).not.toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: /Delete my account/ }));

    await userEvent.click(screen.getByRole("button", { name: "Permanently delete account" }));
    expect(await screen.findByText("Enter your password to confirm")).toBeInTheDocument();
    expect(api.deleteAccount).not.toHaveBeenCalled();
  });

  it("can be cancelled", async () => {
    renderWith(<DeleteAccount />);
    await userEvent.click(screen.getByRole("button", { name: /Delete my account/ }));
    await userEvent.click(screen.getByRole("button", { name: "Cancel" }));
    expect(screen.getByRole("button", { name: /Delete my account/ })).toBeInTheDocument();
  });

  it("deletes and leaves for the login page", async () => {
    api.deleteAccount.mockResolvedValue(undefined);
    renderWith(<DeleteAccount />);
    await userEvent.click(screen.getByRole("button", { name: /Delete my account/ }));
    await userEvent.type(screen.getByLabelText("Confirm with your password"), "correct-horse-9");
    await userEvent.click(screen.getByRole("button", { name: "Permanently delete account" }));

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/login?deleted=1"));
    expect(api.deleteAccount.mock.calls[0][0]).toBe("correct-horse-9");
  });

  it("stays put and flags the field on a wrong password", async () => {
    api.deleteAccount.mockRejectedValue(apiError("INVALID_CURRENT_PASSWORD"));
    renderWith(<DeleteAccount />);
    await userEvent.click(screen.getByRole("button", { name: /Delete my account/ }));
    await userEvent.type(screen.getByLabelText("Confirm with your password"), "wrong-password-1");
    await userEvent.click(screen.getByRole("button", { name: "Permanently delete account" }));

    expect(await screen.findByText("That is not your password")).toBeInTheDocument();
    expect(router.replace).not.toHaveBeenCalled();
  });
});

describe("AvatarUploader", () => {
  const file = (name: string, type: string, size = 100) => new File([new Uint8Array(size)], name, { type });
  const pick = (f: File) => userEvent.upload(screen.getByLabelText("Profile photo file"), f, { applyAccept: false });

  beforeEach(() => {
    URL.createObjectURL = vi.fn(() => "blob:preview");
    URL.revokeObjectURL = vi.fn();
  });

  it("uploads a valid image", async () => {
    api.uploadAvatar.mockResolvedValue({ ...user, avatarUrl: "/api/v1/files/abc" });
    renderWith(<AvatarUploader user={user} />);
    const f = file("me.png", "image/png");
    await pick(f);
    await waitFor(() => expect(api.uploadAvatar).toHaveBeenCalled());
    expect(api.uploadAvatar.mock.calls[0][0]).toBe(f);
  });

  it("rejects the wrong type or size without calling the server", async () => {
    renderWith(<AvatarUploader user={user} />);
    await pick(file("anim.gif", "image/gif"));
    expect(await screen.findByRole("alert")).toHaveTextContent("JPEG or PNG");
    await pick(file("huge.png", "image/png", 5 * 1024 * 1024 + 1));
    expect(await screen.findByRole("alert")).toHaveTextContent("5 MB");
    expect(api.uploadAvatar).not.toHaveBeenCalled();
  });

  it("shows the server's reason when it refuses the file", async () => {
    api.uploadAvatar.mockRejectedValue(apiError("INVALID_FILE", "That image could not be read."));
    renderWith(<AvatarUploader user={user} />);
    await pick(file("bad.png", "image/png"));
    expect(await screen.findByRole("alert")).toHaveTextContent("could not be read");
  });

  it("offers removal only when there is a photo", async () => {
    const { unmount } = renderWith(<AvatarUploader user={user} />);
    expect(screen.queryByRole("button", { name: /Remove/ })).not.toBeInTheDocument();
    unmount();

    api.removeAvatar.mockResolvedValue(user);
    renderWith(<AvatarUploader user={{ ...user, avatarUrl: "/api/v1/files/abc" }} />);
    await userEvent.click(screen.getByRole("button", { name: /Remove/ }));
    await waitFor(() => expect(api.removeAvatar).toHaveBeenCalled());
  });
});
