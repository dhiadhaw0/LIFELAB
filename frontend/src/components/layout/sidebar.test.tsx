import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { NAV_ITEMS } from "@/lib/navigation";
import { Sidebar } from "./sidebar";

const pathname = vi.hoisted(() => ({ value: "/dashboard" }));
vi.mock("next/navigation", () => ({ usePathname: () => pathname.value }));
// The user menu needs a session; it has its own tests.
vi.mock("@/features/auth/components/user-menu", () => ({ UserMenu: () => null }));
// The unread badge asks the server; it has its own test.
vi.mock("@/features/connect/components/unread-badge", () => ({ UnreadBadge: () => null }));

describe("Sidebar", () => {
  it("lists every section from the navigation model", () => {
    render(<Sidebar />);
    for (const item of NAV_ITEMS) {
      expect(screen.getByRole("link", { name: item.label })).toHaveAttribute("href", item.href);
    }
  });

  it("marks only the current section with aria-current", () => {
    pathname.value = "/read/books/42";
    render(<Sidebar />);
    expect(screen.getByRole("link", { name: "Read" })).toHaveAttribute("aria-current", "page");
    expect(screen.getByRole("link", { name: "Write" })).not.toHaveAttribute("aria-current");
  });
});
