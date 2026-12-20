import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, fireEvent, render, screen } from "@testing-library/react";
import type { ReactNode } from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError } from "@/lib/api/errors";
import type { Post } from "../types";
import { PostEditor } from "./post-editor";

const router = vi.hoisted(() => ({ push: vi.fn(), replace: vi.fn() }));
vi.mock("next/navigation", () => ({ useRouter: () => router }));

const api = vi.hoisted(() => ({
  update: vi.fn(),
  publish: vi.fn(),
  unpublish: vi.fn(),
  remove: vi.fn(),
  uploadCover: vi.fn(),
  categories: vi.fn(),
  tags: vi.fn(),
}));
vi.mock("../api", async (orig) => ({ ...(await orig<typeof import("../api")>()), writeApi: api }));

const base: Post = {
  id: "11111111-1111-4111-8111-111111111111",
  kind: "ARTICLE",
  status: "DRAFT",
  title: "",
  excerpt: "",
  wordCount: 0,
  readingMinutes: 0,
  tags: [],
  content: "",
  createdAt: "2026-01-01T00:00:00Z",
  updatedAt: "2026-01-01T00:00:00Z",
  author: { id: "u1", displayName: "Ada" },
  mine: true,
  version: 0,
};

function renderEditor(post: Partial<Post> = {}) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } });
  const wrap = ({ children }: { children: ReactNode }) => <QueryClientProvider client={client}>{children}</QueryClientProvider>;
  return render(<PostEditor post={{ ...base, ...post }} />, { wrapper: wrap });
}

const type = (label: string, value: string) => fireEvent.change(screen.getByLabelText(label), { target: { value } });
const wait = (ms: number) => act(() => vi.advanceTimersByTimeAsync(ms));

beforeEach(() => {
  vi.useFakeTimers({ shouldAdvanceTime: true });
  vi.clearAllMocks();
  api.categories.mockResolvedValue([{ slug: "technology", name: "Technology" }]);
  api.tags.mockResolvedValue([]);
  api.update.mockImplementation(async (_id, draft, version) => ({ ...base, ...draft, version: version + 1 }));
});
afterEach(() => vi.useRealTimers());

describe("PostEditor", () => {
  it("autosaves after a pause, sending the current version, and chains versions", async () => {
    renderEditor();
    type("Title", "My first post");
    expect(screen.getByRole("status")).toHaveTextContent("Unsaved changes");
    expect(api.update).not.toHaveBeenCalled();

    await wait(2100);
    expect(api.update).toHaveBeenCalledTimes(1);
    const [id, draft, version, published] = api.update.mock.calls[0];
    expect(id).toBe(base.id);
    expect(draft).toMatchObject({ title: "My first post", status: "DRAFT" });
    expect([version, published]).toEqual([0, false]);
    expect(screen.getByRole("status")).toHaveTextContent("All changes saved");

    type("Content", "Hello");
    await wait(2100);
    expect(api.update.mock.calls[1][2]).toBe(1); // the version returned by the first save
  });

  it("tells the writer when another tab got there first and stops autosaving", async () => {
    api.update.mockRejectedValue(new ApiError({ status: 409, code: "CONFLICT", message: "changed elsewhere" }));
    renderEditor();
    type("Title", "x");
    await wait(2100);
    expect(screen.getByRole("status")).toHaveTextContent("Changed in another tab");
    expect(screen.getByRole("button", { name: "Reload" })).toBeInTheDocument();
    type("Title", "xy");
    await wait(5000);
    expect(api.update).toHaveBeenCalledTimes(1);
  });

  it("previews Markdown without ever creating raw HTML elements", () => {
    const { container } = renderEditor({ title: "T", content: "Some **bold** words <script>alert(1)</script>" });
    fireEvent.click(screen.getByRole("button", { name: "Preview" }));
    expect(screen.getByText("bold").tagName).toBe("STRONG");
    expect(container.querySelector("script")).toBeNull();
  });

  it("formats the selection with the toolbar", () => {
    renderEditor({ content: "hello world" });
    const box = screen.getByLabelText("Content") as HTMLTextAreaElement;
    box.setSelectionRange(6, 11);
    fireEvent.click(screen.getByRole("button", { name: /Bold/ }));
    expect(box.value).toBe("hello **world**");
  });

  it("asks before publishing, saves pending edits first, then goes live", async () => {
    api.publish.mockResolvedValue({ ...base, status: "PUBLISHED", version: 5, title: "Ready" });
    renderEditor();
    type("Title", "Ready");
    type("Content", "Words");

    fireEvent.click(screen.getByRole("button", { name: "Publish" }));
    expect(screen.getByRole("group", { name: "Confirm publishing" })).toHaveTextContent("Anyone with the link");
    expect(api.publish).not.toHaveBeenCalled();

    await act(async () => {
      fireEvent.click(screen.getByRole("button", { name: "Publish now" }));
    });
    await wait(10);
    expect(api.update).toHaveBeenCalledTimes(1); // the pending edit was flushed...
    expect(api.update.mock.invocationCallOrder[0]).toBeLessThan(api.publish.mock.invocationCallOrder[0]); // ...before publishing
    expect(await screen.findByText("Your article is live.")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Unpublish" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "View public page" })).toHaveAttribute("href", `/p/${base.id}`);
  });

  it("does not publish when the latest edits could not be saved", async () => {
    api.update.mockRejectedValue(new Error("offline"));
    renderEditor();
    type("Title", "Unsaved");
    fireEvent.click(screen.getByRole("button", { name: "Publish" }));
    await act(async () => {
      fireEvent.click(screen.getByRole("button", { name: "Publish now" }));
    });
    await wait(10);
    expect(api.publish).not.toHaveBeenCalled();
    expect(screen.getByText(/was not published/)).toBeInTheDocument();
  });

  it("shows server rules when publishing is refused", async () => {
    api.publish.mockRejectedValue(new ApiError({ status: 422, code: "BUSINESS_RULE_VIOLATION", message: "Add a title before publishing" }));
    renderEditor();
    fireEvent.click(screen.getByRole("button", { name: "Publish" }));
    await act(async () => {
      fireEvent.click(screen.getByRole("button", { name: "Publish now" }));
    });
    await wait(10);
    expect(await screen.findByText("Add a title before publishing")).toBeInTheDocument();
  });

  it("lets the author unpublish, which makes the post private", async () => {
    api.unpublish.mockResolvedValue({ ...base, status: "PRIVATE", version: 3 });
    renderEditor({ status: "PUBLISHED", title: "Live", content: "Words", version: 2 });
    expect(screen.getByText(/This article is live/)).toBeInTheDocument();
    await act(async () => {
      fireEvent.click(screen.getByRole("button", { name: "Unpublish" }));
    });
    await wait(10);
    expect(api.unpublish).toHaveBeenCalledWith(base.id);
    expect(await screen.findByText(/no longer public/)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Publish" })).toBeInTheDocument();
    await wait(3000);
    expect(api.update).not.toHaveBeenCalled(); // switching status is not an unsaved edit
  });

  it("never offers publishing for a journal entry", () => {
    renderEditor({ kind: "JOURNAL" });
    expect(screen.queryByRole("button", { name: "Publish" })).not.toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Details" }));
    expect(screen.getByText(/always private/)).toBeInTheDocument();
    expect(screen.queryByText("Cover image")).not.toBeInTheDocument();
  });

  it("does not send a status for a published article, whose status cannot change by saving", async () => {
    renderEditor({ status: "PUBLISHED", title: "Live", content: "Words", version: 2 });
    type("Content", "Words and more");
    await wait(2100);
    expect(api.update.mock.calls[0][3]).toBe(true);
  });

  it("deletes only after a second, explicit confirmation", async () => {
    api.remove.mockResolvedValue(undefined);
    renderEditor();
    fireEvent.click(screen.getByRole("button", { name: "Details" }));
    fireEvent.click(screen.getByRole("button", { name: /Delete this post/ }));
    expect(api.remove).not.toHaveBeenCalled();
    await act(async () => {
      fireEvent.click(screen.getByRole("button", { name: "Yes, delete permanently" }));
    });
    await wait(10);
    expect(api.remove.mock.calls[0][0]).toBe(base.id);
    expect(router.push).toHaveBeenCalledWith("/write");
  });
});
