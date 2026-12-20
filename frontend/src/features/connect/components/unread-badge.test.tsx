import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

const api = vi.hoisted(() => ({ unreadCount: vi.fn() }));
vi.mock("../api", () => ({ connectApi: api }));

import { UnreadBadge } from "./unread-badge";

function renderBadge() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <UnreadBadge />
    </QueryClientProvider>,
  );
}

describe("UnreadBadge", () => {
  beforeEach(() => vi.clearAllMocks());

  it("shows how many notifications are unread", async () => {
    api.unreadCount.mockResolvedValue({ count: 3 });
    renderBadge();
    expect(await screen.findByText(/unread notifications/)).toBeInTheDocument();
    expect(screen.getByText("3", { exact: false })).toBeInTheDocument();
  });

  it("caps a long count and shows nothing at zero", async () => {
    api.unreadCount.mockResolvedValue({ count: 250 });
    const first = renderBadge();
    expect(await screen.findByText(/99\+/)).toBeInTheDocument();
    first.unmount();

    api.unreadCount.mockResolvedValue({ count: 0 });
    const { container } = renderBadge();
    await vi.waitFor(() => expect(api.unreadCount).toHaveBeenCalledTimes(2));
    expect(container).toBeEmptyDOMElement();
  });
});
