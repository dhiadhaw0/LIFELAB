import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import type { ReactNode } from "react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError } from "@/lib/api/errors";
import type { Book } from "../types";
import { BookDetail } from "./book-detail";

const router = vi.hoisted(() => ({ push: vi.fn(), replace: vi.fn() }));
vi.mock("next/navigation", () => ({ useRouter: () => router }));

const api = vi.hoisted(() => ({
  getBook: vi.fn(),
  updateBook: vi.fn(),
  setProgress: vi.fn(),
  deleteBook: vi.fn(),
  notes: vi.fn(),
  addNote: vi.fn(),
  updateNote: vi.fn(),
  deleteNote: vi.fn(),
  lists: vi.fn(),
  addToList: vi.fn(),
  stats: vi.fn(),
  categories: vi.fn(),
}));
vi.mock("../api", async (orig) => ({ ...(await orig<typeof import("../api")>()), readApi: api }));

const book: Book = {
  id: "b1",
  title: "Dune",
  author: "Frank Herbert",
  category: "Sci-Fi",
  status: "READING",
  currentPage: 100,
  totalPages: 400,
  progressPercent: 25,
  startedOn: "2026-03-01",
  coverUrl: "/api/v1/files/cover-1",
  version: 3,
  createdAt: "2026-03-01T00:00:00Z",
  updatedAt: "2026-03-02T00:00:00Z",
};

function renderDetail() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } });
  const wrap = ({ children }: { children: ReactNode }) => <QueryClientProvider client={client}>{children}</QueryClientProvider>;
  return render(<BookDetail id="b1" />, { wrapper: wrap });
}

beforeEach(() => {
  vi.clearAllMocks();
  api.getBook.mockResolvedValue(book);
  api.notes.mockResolvedValue([]);
  api.lists.mockResolvedValue([{ id: "l1", name: "Summer", bookCount: 0, createdAt: "", updatedAt: "" }]);
  api.updateBook.mockImplementation(async (_id, input) => ({ ...book, ...input, version: input.version + 1 }));
  api.setProgress.mockImplementation(async (_id, page) => ({ ...book, currentPage: page, progressPercent: Math.round((page / 400) * 100), version: 4 }));
});

describe("BookDetail", () => {
  it("shows the book, its dates and an accessible progress bar", async () => {
    renderDetail();
    expect(await screen.findByRole("heading", { level: 1, name: "Dune" })).toBeInTheDocument();
    expect(screen.getByText("Started Mar 1, 2026")).toBeInTheDocument();
    expect(screen.getByRole("progressbar", { name: "Progress in Dune" })).toHaveAttribute("aria-valuenow", "25");
    expect(screen.getByText("100 of 400 pages", { exact: false })).toBeInTheDocument();
  });

  it("explains a missing or foreign book without leaking whether it exists", async () => {
    api.getBook.mockRejectedValue(new ApiError({ status: 404, code: "NOT_FOUND", message: "nope" }));
    renderDetail();
    expect(await screen.findByText("We cannot find that book")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Back to your library" })).toHaveAttribute("href", "/read");
  });

  it("saves a new page number", async () => {
    renderDetail();
    const field = await screen.findByLabelText("Current page");
    const save = screen.getByRole("button", { name: "Save progress" });
    expect(save).toBeDisabled(); // unchanged
    await userEvent.clear(field);
    await userEvent.type(field, "250");
    await userEvent.click(save);
    await waitFor(() => expect(api.setProgress).toHaveBeenCalledWith("b1", 250));
  });

  it("refuses a page beyond the last one before calling the server", async () => {
    renderDetail();
    const field = await screen.findByLabelText("Current page");
    await userEvent.clear(field);
    await userEvent.type(field, "401");
    expect(screen.getByText("Enter a page between 0 and 400.")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Save progress" })).toBeDisabled();
    expect(api.setProgress).not.toHaveBeenCalled();
  });

  it("changes the status with a full replacement that keeps every other field and the version", async () => {
    renderDetail();
    await userEvent.selectOptions(await screen.findByLabelText("Status"), "COMPLETED");
    await waitFor(() => expect(api.updateBook).toHaveBeenCalled());
    const [id, input] = api.updateBook.mock.calls[0];
    expect(id).toBe("b1");
    expect(input).toMatchObject({
      title: "Dune",
      author: "Frank Herbert",
      category: "Sci-Fi",
      totalPages: 400,
      status: "COMPLETED",
      startedOn: "2026-03-01",
      coverFileId: "cover-1",
      version: 3,
    });
  });

  it("rates a book with one click and sends the version it loaded", async () => {
    renderDetail();
    await userEvent.click(await screen.findByRole("radio", { name: "5 stars" }));
    await waitFor(() => expect(api.updateBook).toHaveBeenCalled());
    expect(api.updateBook.mock.calls[0][1]).toMatchObject({ rating: 5, version: 3, title: "Dune" });
  });

  it("saves a review only once it has changed, and clears it when emptied", async () => {
    api.getBook.mockResolvedValue({ ...book, review: "Great" });
    renderDetail();
    const save = await screen.findByRole("button", { name: "Save review" });
    expect(save).toBeDisabled();
    const field = screen.getByLabelText("Review");
    await userEvent.clear(field);
    await userEvent.click(save);
    await waitFor(() => expect(api.updateBook).toHaveBeenCalled());
    expect(api.updateBook.mock.calls[0][1].review).toBeUndefined();
  });

  it("tells the reader when the book was changed somewhere else instead of overwriting it", async () => {
    api.updateBook.mockRejectedValue(new ApiError({ status: 409, code: "CONFLICT", message: "stale" }));
    renderDetail();
    await userEvent.click(await screen.findByRole("radio", { name: "2 stars" }));
    expect(await screen.findByText(/changed somewhere else/)).toBeInTheDocument();
  });

  it("asks twice before deleting, then returns to the library", async () => {
    api.deleteBook.mockResolvedValue(undefined);
    renderDetail();
    await userEvent.click(await screen.findByRole("button", { name: /Delete book/ }));
    expect(api.deleteBook).not.toHaveBeenCalled();
    await userEvent.click(screen.getByRole("button", { name: "Yes, delete this book" }));
    await waitFor(() => expect(router.push).toHaveBeenCalledWith("/read"));
    expect(api.deleteBook.mock.calls[0][0]).toBe("b1");
  });

  it("adds the book to a chosen list", async () => {
    api.addToList.mockResolvedValue({ id: "l1", name: "Summer", bookCount: 1, books: [], createdAt: "", updatedAt: "" });
    renderDetail();
    await userEvent.selectOptions(await screen.findByLabelText("Add to a reading list"), "l1");
    await userEvent.click(screen.getByRole("button", { name: "Add to list" }));
    expect(await screen.findByText("Added to Summer.")).toBeInTheDocument();
    expect(api.addToList).toHaveBeenCalledWith("l1", "b1");
  });
});

describe("notes and quotations", () => {
  beforeEach(() => {
    api.notes.mockResolvedValue([
      { id: "n1", bookId: "b1", type: "QUOTE", content: "Fear is the mind-killer.", page: 12, createdAt: "", updatedAt: "" },
      { id: "n2", bookId: "b1", type: "NOTE", content: "Reread chapter 3", createdAt: "", updatedAt: "" },
    ]);
    api.addNote.mockResolvedValue({});
  });

  it("lists quotations as quotations, with their page", async () => {
    renderDetail();
    expect(await screen.findByText("Fear is the mind-killer.")).toBeInTheDocument();
    expect(screen.getByText("Page 12")).toBeInTheDocument();
    expect(screen.getByText("Reread chapter 3")).toBeInTheDocument();
  });

  it("adds a quotation with a page", async () => {
    renderDetail();
    await screen.findByText("Reread chapter 3");
    const add = screen.getByRole("heading", { name: "Add a note or quotation" }).parentElement as HTMLElement;
    await userEvent.selectOptions(add.querySelector("select") as HTMLSelectElement, "QUOTE");
    await userEvent.type(add.querySelector("textarea") as HTMLTextAreaElement, "A beginning is the time for taking the most delicate care.");
    await userEvent.type(screen.getAllByLabelText("Page (optional)")[0], "5");
    await userEvent.click(screen.getByRole("button", { name: "Add" }));
    await waitFor(() => expect(api.addNote).toHaveBeenCalled());
    expect(api.addNote.mock.calls[0]).toEqual(["b1", { type: "QUOTE", content: "A beginning is the time for taking the most delicate care.", page: 5 }]);
  });

  it("will not add empty text", async () => {
    renderDetail();
    await screen.findByText("Reread chapter 3");
    await userEvent.click(screen.getByRole("button", { name: "Add" }));
    expect(await screen.findByText("Write something first")).toBeInTheDocument();
    expect(api.addNote).not.toHaveBeenCalled();
  });

  it("filters by type through the server", async () => {
    renderDetail();
    await screen.findByText("Reread chapter 3");
    await userEvent.click(screen.getByRole("tab", { name: "Quotations" }));
    await waitFor(() => expect(api.notes).toHaveBeenCalledWith("b1", "QUOTE"));
  });
});
