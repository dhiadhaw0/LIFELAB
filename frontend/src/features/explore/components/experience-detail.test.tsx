import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import type { ReactNode } from "react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError } from "@/lib/api/errors";
import type { Experience } from "../types";
import { ExperienceDetail } from "./experience-detail";

const router = vi.hoisted(() => ({ push: vi.fn(), replace: vi.fn() }));
vi.mock("next/navigation", () => ({ useRouter: () => router }));

const api = vi.hoisted(() => ({
  get: vi.fn(),
  update: vi.fn(),
  setStatus: vi.fn(),
  setVisibility: vi.fn(),
  setFavorite: vi.fn(),
  remove: vi.fn(),
  addImage: vi.fn(),
  updateImage: vi.fn(),
  deleteImage: vi.fn(),
  uploadImage: vi.fn(),
  stats: vi.fn(),
  categories: vi.fn(),
  list: vi.fn(),
  gallery: vi.fn(),
}));
vi.mock("../api", async (orig) => ({ ...(await orig<typeof import("../api")>()), exploreApi: api }));

const experience: Experience = {
  id: "e1",
  title: "Lisbon trip",
  kind: "TRIP",
  status: "DONE",
  description: "Tiles, trams and custard tarts",
  tips: "Walk uphill first",
  location: "Lisbon, Portugal",
  category: "City break",
  latitude: 38.7223,
  longitude: -9.1393,
  startDate: "2026-03-01",
  endDate: "2026-03-05",
  rating: 4,
  favorite: false,
  visibility: "PRIVATE",
  coverUrl: "/api/v1/files/f1",
  version: 3,
  createdAt: "2026-03-01T00:00:00Z",
  updatedAt: "2026-03-02T00:00:00Z",
  images: [{ id: "i1", url: "/api/v1/files/f1", caption: "Alfama at dusk", cover: true, createdAt: "" }],
  mine: true,
};

function renderDetail() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } });
  const wrap = ({ children }: { children: ReactNode }) => <QueryClientProvider client={client}>{children}</QueryClientProvider>;
  return render(<ExperienceDetail id="e1" />, { wrapper: wrap });
}

beforeEach(() => {
  vi.clearAllMocks();
  api.get.mockResolvedValue(experience);
  api.categories.mockResolvedValue([]);
  api.update.mockImplementation(async (_id, input) => ({ ...experience, ...input, version: 4 }));
  api.setStatus.mockImplementation(async (_id, status) => ({ ...experience, status }));
  api.setVisibility.mockImplementation(async (_id, visibility) => ({ ...experience, visibility }));
  api.setFavorite.mockImplementation(async (_id, favorite) => ({ ...experience, favorite }));
});

describe("ExperienceDetail", () => {
  it("shows the experience, its dates, rating and an OpenStreetMap link built from the coordinates", async () => {
    renderDetail();
    expect(await screen.findByRole("heading", { level: 1, name: "Lisbon trip" })).toBeInTheDocument();
    expect(screen.getByText("Lisbon, Portugal")).toBeInTheDocument();
    expect(screen.getByText("Visited Mar 1, 2026 to Mar 5, 2026")).toBeInTheDocument();
    expect(screen.getByText("38.7223° N, 9.1393° W")).toBeInTheDocument();
    expect(screen.getByText("Walk uphill first")).toBeInTheDocument();
    const map = screen.getByRole("link", { name: /View on OpenStreetMap/ });
    expect(map).toHaveAttribute("href", expect.stringContaining("openstreetmap.org/?mlat=38.7223&mlon=-9.1393"));
    expect(map).toHaveAttribute("rel", expect.stringContaining("noopener"));
  });

  it("explains a missing or foreign experience without leaking whether it exists", async () => {
    api.get.mockRejectedValue(new ApiError({ status: 404, code: "NOT_FOUND", message: "nope" }));
    renderDetail();
    expect(await screen.findByText("We cannot find that experience")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Back to your journal" })).toHaveAttribute("href", "/explore");
  });

  it("shows photos with their caption and marks the cover", async () => {
    renderDetail();
    const photos = await screen.findByRole("list", { name: "Experience photos" });
    expect(within(photos).getByText("Alfama at dusk", { selector: "p" })).toBeInTheDocument();
    expect(within(photos).getByText("Cover photo")).toBeInTheDocument();
    expect(within(photos).getByRole("link", { name: "Open photo: Alfama at dusk full size" })).toHaveAttribute("href", "/api/v1/files/f1");
  });

  it("changes the status through the status endpoint", async () => {
    renderDetail();
    await userEvent.selectOptions(await screen.findByLabelText("Status"), "PLANNED");
    await waitFor(() => expect(api.setStatus).toHaveBeenCalledWith("e1", "PLANNED"));
  });

  it("offers a rating only once visited, and saves it with the rest sent back unchanged", async () => {
    const { unmount } = renderDetail();
    await userEvent.click(await screen.findByRole("radio", { name: "5 stars" }));
    await waitFor(() => expect(api.update).toHaveBeenCalled());
    expect(api.update.mock.calls[0][1]).toMatchObject({
      title: "Lisbon trip",
      kind: "TRIP",
      status: "DONE",
      location: "Lisbon, Portugal",
      latitude: 38.7223,
      longitude: -9.1393,
      startDate: "2026-03-01",
      endDate: "2026-03-05",
      visibility: "PRIVATE",
      rating: 5,
      version: 3,
    });
    unmount();

    api.get.mockResolvedValue({ ...experience, status: "WISHLIST", rating: undefined });
    renderDetail();
    expect(await screen.findByText("You can rate it once you have been.")).toBeInTheDocument();
    expect(screen.queryByRole("radiogroup", { name: "Your rating" })).toBeNull();
  });

  it("toggles the favourite", async () => {
    renderDetail();
    const button = await screen.findByRole("button", { name: "Add to favourites" });
    expect(button).toHaveAttribute("aria-pressed", "false");
    await userEvent.click(button);
    await waitFor(() => expect(api.setFavorite).toHaveBeenCalledWith("e1", true));
  });

  it("asks for confirmation before making an experience public, and shows who can see it", async () => {
    renderDetail();
    expect(await screen.findByText(/Only you can see this experience/)).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "Make public" }));
    expect(api.setVisibility).not.toHaveBeenCalled();
    await userEvent.click(screen.getByRole("button", { name: "Yes, make it public" }));
    await waitFor(() => expect(api.setVisibility).toHaveBeenCalledWith("e1", "PUBLIC"));
    expect(await screen.findByRole("link", { name: /View public page/ })).toHaveAttribute("href", "/x/e1");
    await userEvent.click(screen.getByRole("button", { name: "Make private" }));
    await waitFor(() => expect(api.setVisibility).toHaveBeenLastCalledWith("e1", "PRIVATE"));
  });

  it("cancels sharing without calling the server", async () => {
    renderDetail();
    await userEvent.click(await screen.findByRole("button", { name: "Make public" }));
    await userEvent.click(screen.getByRole("button", { name: "Cancel" }));
    expect(api.setVisibility).not.toHaveBeenCalled();
    expect(screen.getByRole("button", { name: "Make public" })).toBeInTheDocument();
  });

  it("saves edited details as a full replacement that keeps the rating and version", async () => {
    renderDetail();
    await userEvent.click(await screen.findByRole("button", { name: "Edit details" }));
    const title = screen.getByLabelText("Title");
    await userEvent.clear(title);
    await userEvent.type(title, "Lisbon in March");
    await userEvent.click(screen.getByRole("button", { name: "Save changes" }));
    await waitFor(() => expect(api.update).toHaveBeenCalled());
    expect(api.update.mock.calls[0][1]).toMatchObject({ title: "Lisbon in March", rating: 4, version: 3, latitude: 38.7223 });
  });

  it("explains a conflicting edit", async () => {
    api.update.mockRejectedValue(new ApiError({ status: 409, code: "CONFLICT", message: "stale" }));
    renderDetail();
    await userEvent.click(await screen.findByRole("button", { name: "Edit details" }));
    await userEvent.click(screen.getByRole("button", { name: "Save changes" }));
    expect(await screen.findByText(/changed somewhere else/)).toBeInTheDocument();
  });

  it("asks twice before deleting, then returns to the journal", async () => {
    api.remove.mockResolvedValue(undefined);
    renderDetail();
    await userEvent.click(await screen.findByRole("button", { name: "Delete experience" }));
    expect(api.remove).not.toHaveBeenCalled();
    await userEvent.click(screen.getByRole("button", { name: "Yes, delete this experience" }));
    await waitFor(() => expect(api.remove).toHaveBeenCalledWith("e1"));
    await waitFor(() => expect(router.push).toHaveBeenCalledWith("/explore"));
  });

  it("rejects an oversized or non-image photo before uploading", async () => {
    renderDetail();
    const input = await screen.findByLabelText("Photo file");
    await userEvent.upload(input, new File(["x"], "notes.txt", { type: "text/plain" }), { applyAccept: false });
    expect(await screen.findByText("Choose a JPEG or PNG image.")).toBeInTheDocument();
    expect(api.uploadImage).not.toHaveBeenCalled();
  });

  it("uploads a photo then attaches it to the experience", async () => {
    api.uploadImage.mockResolvedValue({ id: "f2", url: "/api/v1/files/f2" });
    api.addImage.mockResolvedValue({ id: "i2", url: "/api/v1/files/f2", cover: false, createdAt: "" });
    renderDetail();
    const input = await screen.findByLabelText("Photo file");
    await userEvent.upload(input, new File(["x"], "a.png", { type: "image/png" }));
    await waitFor(() => expect(api.addImage).toHaveBeenCalledWith("e1", { fileId: "f2", caption: undefined, cover: undefined }));
  });
});
