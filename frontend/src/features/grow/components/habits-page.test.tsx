import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import type { ReactNode } from "react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { addDays, formatDay, localToday } from "../format";
import type { Habit } from "../types";
import { HabitsPage } from "./habits-page";

const api = vi.hoisted(() => ({
  habits: vi.fn(),
  createHabit: vi.fn(),
  updateHabit: vi.fn(),
  deleteHabit: vi.fn(),
  markHabit: vi.fn(),
  unmarkHabit: vi.fn(),
}));
vi.mock("../api", async (orig) => ({ ...(await orig<typeof import("../api")>()), growApi: api }));

const today = localToday();
const habit: Habit = {
  id: "h1",
  name: "Stretch",
  targetPerWeek: 5,
  archived: false,
  version: 0,
  createdAt: "2026-03-01T00:00:00Z",
  doneToday: false,
  weekCount: 1,
  currentStreak: 1,
  last30Count: 3,
  doneDates: [addDays(today, -1)],
};

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } });
  const wrap = ({ children }: { children: ReactNode }) => <QueryClientProvider client={client}>{children}</QueryClientProvider>;
  return render(<HabitsPage />, { wrapper: wrap });
}

describe("HabitsPage", () => {
  beforeEach(() => {
    vi.resetAllMocks();
    api.habits.mockImplementation((archived: boolean) => Promise.resolve(archived ? [] : [habit]));
  });

  it("shows the habit with the days already done pressed", async () => {
    renderPage();
    const yesterday = await screen.findByRole("button", { name: `Stretch on ${formatDay(addDays(today, -1))}` });
    expect(yesterday).toHaveAttribute("aria-pressed", "true");
    expect(screen.getByRole("button", { name: `Stretch on ${formatDay(today)}` })).toHaveAttribute("aria-pressed", "false");
  });

  it("ticks a day for that habit", async () => {
    api.markHabit.mockResolvedValue({ ...habit, doneToday: true, doneDates: [...habit.doneDates, today] });
    renderPage();
    await userEvent.click(await screen.findByRole("button", { name: `Stretch on ${formatDay(today)}` }));
    await waitFor(() => expect(api.markHabit).toHaveBeenCalledWith("h1", today));
  });

  it("unticks a day that was done", async () => {
    api.unmarkHabit.mockResolvedValue({ ...habit, doneDates: [] });
    renderPage();
    await userEvent.click(await screen.findByRole("button", { name: `Stretch on ${formatDay(addDays(today, -1))}` }));
    await waitFor(() => expect(api.unmarkHabit).toHaveBeenCalledWith("h1", addDays(today, -1)));
  });

  it("asks for a name before adding a habit", async () => {
    renderPage();
    const form = (await screen.findByRole("region", { name: "New habit" })) as HTMLElement;
    await userEvent.click(within(form).getByRole("button", { name: "Add habit" }));
    expect(await within(form).findByText("Name the habit")).toBeInTheDocument();
    expect(api.createHabit).not.toHaveBeenCalled();
  });
});
