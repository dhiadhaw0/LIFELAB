import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import type { ReactNode } from "react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import type { PageResponse } from "@/lib/api/types";
import type { Moment } from "../types";
import { TimelinePage } from "./timeline-page";

const api = vi.hoisted(() => ({ timeline: vi.fn(), recap: vi.fn(), createMoment: vi.fn(), updateMoment: vi.fn(), deleteMoment: vi.fn() }));
vi.mock("../api", async (orig) => ({ ...(await orig<typeof import("../api")>()), journeyApi: api }));

const items: Moment[] = [
  { kind: "BOOK_FINISHED", module: "READ", id: "b1", date: "2026-03-20", title: "Dune", detail: "by Frank Herbert" },
  { kind: "LIFE_MOMENT", module: "JOURNEY", id: "m1", date: "2026-03-02", title: "Moved to Lisbon", detail: "New city", version: 0 },
  { kind: "GOAL_ACHIEVED", module: "GROW", id: "g1", date: "2026-02-11", title: "Run a 10k" },
];

function page(list: Moment[]): PageResponse<Moment> {
  return { items: list, page: 0, size: 20, totalItems: list.length, totalPages: 1, last: true };
}

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } });
  const wrap = ({ children }: { children: ReactNode }) => <QueryClientProvider client={client}>{children}</QueryClientProvider>;
  return render(<TimelinePage />, { wrapper: wrap });
}

describe("TimelinePage", () => {
  beforeEach(() => {
    vi.resetAllMocks();
    api.timeline.mockResolvedValue(page(items));
  });

  it("groups the moments under their month and links to what they are about", async () => {
    renderPage();
    const march = await screen.findByRole("region", { name: "March 2026" });
    expect(within(march).getByRole("link", { name: "Dune" })).toHaveAttribute("href", "/read/b1");
    expect(within(march).getByRole("heading", { name: "Moved to Lisbon" })).toBeInTheDocument();
    expect(within(march).queryByRole("link", { name: "Moved to Lisbon" })).toBeNull(); // a life moment has no page
    const feb = screen.getByRole("region", { name: "February 2026" });
    expect(within(feb).getByRole("link", { name: "Run a 10k" })).toHaveAttribute("href", "/grow/goals/g1");
  });

  it("only offers edit and delete on the moments you wrote yourself", async () => {
    renderPage();
    await screen.findByText("Dune");
    expect(screen.getAllByRole("button", { name: /^Edit/ })).toHaveLength(1);
    expect(screen.getAllByRole("button", { name: "Delete" })).toHaveLength(1);
  });

  it("asks the server for one part of LIFELAB at a time", async () => {
    renderPage();
    await screen.findByText("Dune");
    api.timeline.mockResolvedValue(page([items[2]]));
    await userEvent.click(screen.getByRole("tab", { name: "Grow" }));
    await waitFor(() => expect(api.timeline).toHaveBeenLastCalledWith(expect.objectContaining({ module: "GROW", page: 0 })));
  });

  it("explains an empty timeline", async () => {
    api.timeline.mockResolvedValue(page([]));
    renderPage();
    expect(await screen.findByText("Your timeline starts here")).toBeInTheDocument();
  });

  it("asks for a title before adding a moment", async () => {
    renderPage();
    await userEvent.click(await screen.findByRole("button", { name: "Add a moment" }));
    const form = screen.getByRole("region", { name: "New moment" });
    await userEvent.click(within(form).getByRole("button", { name: "Add to my timeline" }));
    expect(await within(form).findByText("Give the moment a name")).toBeInTheDocument();
    expect(api.createMoment).not.toHaveBeenCalled();
  });

  it("sends a new moment as written", async () => {
    api.createMoment.mockResolvedValue({ ...items[1], id: "m2" });
    renderPage();
    await userEvent.click(await screen.findByRole("button", { name: "Add a moment" }));
    const form = screen.getByRole("region", { name: "New moment" });
    await userEvent.type(within(form).getByLabelText("What happened"), "Got a puppy");
    await userEvent.click(within(form).getByRole("button", { name: "Add to my timeline" }));
    await waitFor(() => expect(api.createMoment).toHaveBeenCalledWith(expect.objectContaining({ title: "Got a puppy", note: undefined })));
  });
});
