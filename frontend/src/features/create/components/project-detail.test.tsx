import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import type { ReactNode } from "react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError } from "@/lib/api/errors";
import type { Project } from "../types";
import { ProjectDetail } from "./project-detail";

const router = vi.hoisted(() => ({ push: vi.fn(), replace: vi.fn() }));
vi.mock("next/navigation", () => ({ useRouter: () => router }));

const api = vi.hoisted(() => ({
  get: vi.fn(),
  update: vi.fn(),
  setStatus: vi.fn(),
  remove: vi.fn(),
  addStep: vi.fn(),
  updateStep: vi.fn(),
  deleteStep: vi.fn(),
  reorderSteps: vi.fn(),
  addMaterial: vi.fn(),
  updateMaterial: vi.fn(),
  deleteMaterial: vi.fn(),
  addImage: vi.fn(),
  updateImage: vi.fn(),
  deleteImage: vi.fn(),
  uploadImage: vi.fn(),
  stats: vi.fn(),
  categories: vi.fn(),
  list: vi.fn(),
  gallery: vi.fn(),
}));
vi.mock("../api", async (orig) => ({ ...(await orig<typeof import("../api")>()), createApi: api }));

const project: Project = {
  id: "p1",
  title: "Oak shelf",
  description: "A wall shelf for the hall",
  category: "Woodworking",
  status: "IN_PROGRESS",
  difficulty: "BEGINNER",
  progressPercent: 50,
  startDate: "2026-03-01",
  targetDate: "2026-04-01",
  estimatedBudget: 100,
  budgetCurrency: "EUR",
  materialsCost: 34.49,
  version: 3,
  createdAt: "2026-03-01T00:00:00Z",
  updatedAt: "2026-03-02T00:00:00Z",
  steps: [
    { id: "s1", position: 0, title: "Cut the boards", done: true, doneAt: "2026-03-02T00:00:00Z", createdAt: "" },
    { id: "s2", position: 1, title: "Sand", description: "Start at 80 grit", done: false, createdAt: "" },
  ],
  materials: [
    { id: "m1", kind: "MATERIAL", name: "Oak board", quantity: "2 m", cost: 24.5, acquired: true },
    { id: "m2", kind: "TOOL", name: "Hand saw", acquired: false },
  ],
  images: [{ id: "i1", url: "/api/v1/files/f1", caption: "Glue-up", stepId: "s2", finalPhoto: false, createdAt: "" }],
};

function renderDetail() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } });
  const wrap = ({ children }: { children: ReactNode }) => <QueryClientProvider client={client}>{children}</QueryClientProvider>;
  return render(<ProjectDetail id="p1" />, { wrapper: wrap });
}

beforeEach(() => {
  vi.clearAllMocks();
  api.get.mockResolvedValue(project);
  api.categories.mockResolvedValue([]);
  api.updateStep.mockImplementation(async (_id, _stepId, input) => ({ id: "s2", position: 1, createdAt: "", ...input }));
  api.reorderSteps.mockResolvedValue([]);
  api.setStatus.mockImplementation(async (_id, status) => ({ ...project, status, progressPercent: 100 }));
  api.update.mockImplementation(async (_id, input) => ({ ...project, ...input, version: 4 }));
  api.addStep.mockResolvedValue({ id: "s3", position: 2, title: "Oil", done: false, createdAt: "" });
});

describe("ProjectDetail", () => {
  it("shows the project, its dates, budget and an accessible progress bar", async () => {
    renderDetail();
    expect(await screen.findByRole("heading", { level: 1, name: "Oak shelf" })).toBeInTheDocument();
    expect(screen.getByText("Mar 1, 2026")).toBeInTheDocument();
    expect(screen.getByText("€100.00")).toBeInTheDocument();
    expect(screen.getByRole("progressbar", { name: "Progress on Oak shelf" })).toHaveAttribute("aria-valuenow", "50");
    expect(screen.getByText("50% · 1 of 2 steps done")).toBeInTheDocument();
  });

  it("explains a missing or foreign project without leaking whether it exists", async () => {
    api.get.mockRejectedValue(new ApiError({ status: 404, code: "NOT_FOUND", message: "nope" }));
    renderDetail();
    expect(await screen.findByText("We cannot find that project")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Back to your workshop" })).toHaveAttribute("href", "/create");
  });

  it("lists the steps in order, ticked or not, and ticks one off", async () => {
    renderDetail();
    const done = await screen.findByRole("checkbox", { name: "Cut the boards" });
    const todo = screen.getByRole("checkbox", { name: "Sand" });
    expect(done).toBeChecked();
    expect(todo).not.toBeChecked();
    expect(screen.getByText("Start at 80 grit")).toBeInTheDocument();
    await userEvent.click(todo);
    await waitFor(() =>
      expect(api.updateStep).toHaveBeenCalledWith("p1", "s2", { title: "Sand", description: "Start at 80 grit", done: true }),
    );
  });

  it("reorders steps with the move buttons and disables them at the ends", async () => {
    renderDetail();
    expect(await screen.findByRole("button", { name: "Move “Cut the boards” up" })).toBeDisabled();
    expect(screen.getByRole("button", { name: "Move “Sand” down" })).toBeDisabled();
    await userEvent.click(screen.getByRole("button", { name: "Move “Sand” up" }));
    await waitFor(() => expect(api.reorderSteps).toHaveBeenCalledWith("p1", ["s2", "s1"]));
  });

  it("adds a step", async () => {
    renderDetail();
    await userEvent.type(await screen.findByLabelText("New step"), "Oil");
    await userEvent.click(screen.getByRole("button", { name: "Add step" }));
    await waitFor(() => expect(api.addStep).toHaveBeenCalledWith("p1", { title: "Oil", description: undefined }));
  });

  it("refuses an empty step before calling the server", async () => {
    renderDetail();
    await userEvent.click(await screen.findByRole("button", { name: "Add step" }));
    expect(await screen.findByText("Name the step")).toBeInTheDocument();
    expect(api.addStep).not.toHaveBeenCalled();
  });

  it("separates materials from tools and shows the listed cost against the budget", async () => {
    renderDetail();
    const materials = await screen.findByRole("list", { name: "Materials" });
    const tools = screen.getByRole("list", { name: "Tools" });
    expect(within(materials).getByText("Oak board")).toBeInTheDocument();
    expect(within(tools).getByText("Hand saw")).toBeInTheDocument();
    expect(screen.getByText(/Listed cost €34\.49 of €100\.00/)).toBeInTheDocument();
  });

  it("shows photos with their caption and step, and links to the full-size image", async () => {
    renderDetail();
    const photos = await screen.findByRole("list", { name: "Project photos" });
    expect(within(photos).getByText("Glue-up", { selector: "p" })).toBeInTheDocument();
    expect(within(photos).getByText("Step: Sand")).toBeInTheDocument();
    expect(within(photos).getByRole("link", { name: "Open photo: Glue-up full size" })).toHaveAttribute("href", "/api/v1/files/f1");
  });

  it("changes the status through the status endpoint", async () => {
    renderDetail();
    await userEvent.selectOptions(await screen.findByLabelText("Status"), "COMPLETED");
    await waitFor(() => expect(api.setStatus).toHaveBeenCalledWith("p1", "COMPLETED"));
  });

  it("offers to complete a project whose steps are all done", async () => {
    api.get.mockResolvedValue({ ...project, progressPercent: 100, steps: project.steps.map((s) => ({ ...s, done: true })) });
    renderDetail();
    await userEvent.click(await screen.findByRole("button", { name: "Mark as completed" }));
    await waitFor(() => expect(api.setStatus).toHaveBeenCalledWith("p1", "COMPLETED"));
  });

  it("offers a hand-set percentage only for a started project without steps", async () => {
    const { unmount } = renderDetail();
    await screen.findByRole("heading", { level: 1, name: "Oak shelf" });
    expect(screen.queryByLabelText("Progress (%)")).toBeNull(); // it has steps
    unmount();

    api.get.mockResolvedValue({ ...project, steps: [], progressPercent: 20 });
    renderDetail();
    const field = await screen.findByLabelText("Progress (%)");
    await userEvent.clear(field);
    await userEvent.type(field, "65");
    await userEvent.click(screen.getByRole("button", { name: "Save progress" }));
    await waitFor(() => expect(api.update).toHaveBeenCalled());
    expect(api.update.mock.calls[0][1]).toMatchObject({ title: "Oak shelf", progressPercent: 65, version: 3 });
  });

  it("saves the notes with the rest of the project sent back unchanged", async () => {
    renderDetail();
    await userEvent.type(await screen.findByRole("textbox", { name: "Personal notes" }), "Use the router next time");
    await userEvent.click(screen.getByRole("button", { name: "Save notes" }));
    await waitFor(() => expect(api.update).toHaveBeenCalled());
    const [, body] = api.update.mock.calls[0];
    expect(body).toMatchObject({
      title: "Oak shelf",
      description: "A wall shelf for the hall",
      category: "Woodworking",
      status: "IN_PROGRESS",
      difficulty: "BEGINNER",
      startDate: "2026-03-01",
      targetDate: "2026-04-01",
      estimatedBudget: 100,
      budgetCurrency: "EUR",
      notes: "Use the router next time",
      version: 3,
    });
    expect(body).not.toHaveProperty("progressPercent");
  });

  it("asks twice before deleting, then returns to the workshop", async () => {
    api.remove.mockResolvedValue(undefined);
    renderDetail();
    await userEvent.click(await screen.findByRole("button", { name: "Delete project" }));
    expect(api.remove).not.toHaveBeenCalled();
    await userEvent.click(screen.getByRole("button", { name: "Yes, delete this project" }));
    await waitFor(() => expect(api.remove).toHaveBeenCalledWith("p1"));
    await waitFor(() => expect(router.push).toHaveBeenCalledWith("/create"));
  });
});
