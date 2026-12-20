import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import type { ReactNode } from "react";
import { beforeEach, describe, expect, it, vi } from "vitest";

const api = vi.hoisted(() => ({ like: vi.fn(), unlike: vi.fn(), bookmark: vi.fn(), unbookmark: vi.fn() }));
vi.mock("../api", () => ({ connectApi: api }));

import { EngagementBar } from "./engagement-bar";

function renderWith(ui: ReactNode) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } });
  return render(<QueryClientProvider client={client}>{ui}</QueryClientProvider>);
}

const none = { likes: 2, comments: 1, liked: false, bookmarked: false };

describe("EngagementBar", () => {
  beforeEach(() => vi.clearAllMocks());

  it("likes and saves when signed in", async () => {
    api.like.mockResolvedValue({ ...none, likes: 3, liked: true });
    api.bookmark.mockResolvedValue(undefined);
    renderWith(<EngagementBar type="ARTICLE" id="a1" engagement={none} signedIn />);
    const like = screen.getByRole("button", { name: "Like (2)" });
    expect(like).toHaveAttribute("aria-pressed", "false");
    await userEvent.click(like);
    expect(api.like).toHaveBeenCalledWith("ARTICLE", "a1");
    await userEvent.click(screen.getByRole("button", { name: "Save" }));
    expect(api.bookmark).toHaveBeenCalledWith("ARTICLE", "a1");
  });

  it("takes a like back when it is already given", async () => {
    api.unlike.mockResolvedValue(undefined);
    renderWith(<EngagementBar type="EXPERIENCE" id="e1" engagement={{ ...none, liked: true }} signedIn />);
    const like = screen.getByRole("button", { name: "Like (2)" });
    expect(like).toHaveAttribute("aria-pressed", "true");
    await userEvent.click(like);
    expect(api.unlike).toHaveBeenCalledWith("EXPERIENCE", "e1");
  });

  it("shows counts but only an invitation to log in when signed out", () => {
    renderWith(<EngagementBar type="ARTICLE" id="a1" engagement={none} signedIn={false} next="/p/a1" />);
    expect(screen.queryByRole("button", { name: /like/i })).toBeNull();
    expect(screen.getByText("2")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Log in to like, save or comment" })).toHaveAttribute("href", "/login?next=%2Fp%2Fa1");
  });
});
