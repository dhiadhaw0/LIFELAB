import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { __resetApiClientForTests, api, setSessionExpiredHandler } from "./client";
import { ApiError } from "./errors";

const json = (status: number, body?: unknown) =>
  new Response(body === undefined ? null : JSON.stringify(body), {
    status,
    headers: body === undefined ? {} : { "Content-Type": "application/json" },
  });

/** Awaits a call that must reject and returns the ApiError it rejected with. */
const failure = (call: Promise<unknown>) =>
  call.then(
    () => {
      throw new Error("expected the request to fail");
    },
    (e: unknown) => e as ApiError,
  );

describe("api client", () => {
  const fetchMock = vi.fn();

  beforeEach(() => {
    __resetApiClientForTests();
    fetchMock.mockReset();
    vi.stubGlobal("fetch", fetchMock);
    document.cookie = "XSRF-TOKEN=default-token";
  });
  afterEach(() => vi.unstubAllGlobals());

  it("sends credentials and builds the query string, skipping empty values", async () => {
    fetchMock.mockResolvedValue(json(200, { items: [] }));
    await api.get("/posts", { query: { page: 0, q: "", category: undefined, status: "DRAFT" } });
    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toBe("/api/v1/posts?page=0&status=DRAFT");
    expect(init.credentials).toBe("include");
    expect(init.headers["X-XSRF-TOKEN"]).toBeUndefined(); // GET requests never carry it
  });

  it("echoes the CSRF cookie on state-changing requests only", async () => {
    document.cookie = "XSRF-TOKEN=abc123";
    fetchMock.mockResolvedValue(json(201, { id: "1" }));
    await api.post("/posts", { title: "Hello" });
    const [, init] = fetchMock.mock.calls[0];
    expect(init.headers["X-XSRF-TOKEN"]).toBe("abc123");
    expect(init.headers["Content-Type"]).toBe("application/json");
    expect(init.body).toBe(JSON.stringify({ title: "Hello" }));
  });

  it("fetches a CSRF cookie first when a state-changing call is the first request", async () => {
    document.cookie = "XSRF-TOKEN=; Max-Age=0";
    fetchMock.mockImplementation(async (url: string) => {
      if (url === "/api/v1/auth/csrf") {
        document.cookie = "XSRF-TOKEN=fresh";
        return json(204);
      }
      return json(200, {});
    });
    await api.post("/auth/login", { email: "a@b.c", password: "x" });
    expect(fetchMock.mock.calls.map((c) => c[0])).toEqual(["/api/v1/auth/csrf", "/api/v1/auth/login"]);
    expect(fetchMock.mock.calls[1][1].headers["X-XSRF-TOKEN"]).toBe("fresh");
  });

  it("does not force a JSON content type for FormData uploads", async () => {
    fetchMock.mockResolvedValue(json(201, {}));
    await api.post("/files", new FormData());
    expect(fetchMock.mock.calls[0][1].headers["Content-Type"]).toBeUndefined();
  });

  it("returns undefined for 204 responses", async () => {
    fetchMock.mockResolvedValue(json(204));
    await expect(api.delete("/posts/1")).resolves.toBeUndefined();
  });

  it("sends a JSON body with DELETE when given one", async () => {
    fetchMock.mockResolvedValue(json(204));
    await api.delete("/users/me", { password: "secret-pass-1" });
    const init = fetchMock.mock.calls[0][1];
    expect(init.method).toBe("DELETE");
    expect(init.headers["Content-Type"]).toBe("application/json");
    expect(JSON.parse(init.body)).toEqual({ password: "secret-pass-1" });
  });

  it("returns undefined for a bodiless 202 Accepted instead of failing to parse JSON", async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 202 }));
    await expect(api.post("/auth/register", {})).resolves.toBeUndefined();
  });

  it("normalises problem+json errors including field errors", async () => {
    fetchMock.mockResolvedValue(
      json(400, {
        code: "VALIDATION_FAILED",
        detail: "Validation failed",
        errors: [{ field: "title", message: "must not be blank" }],
      }),
    );
    const err = await failure(api.post("/posts", {}));
    expect(err).toBeInstanceOf(ApiError);
    expect(err.status).toBe(400);
    expect(err.code).toBe("VALIDATION_FAILED");
    expect(err.fieldErrors).toEqual([{ field: "title", message: "must not be blank" }]);
  });

  it("maps network failures to a NETWORK_ERROR ApiError", async () => {
    fetchMock.mockRejectedValue(new TypeError("Failed to fetch"));
    const err = await failure(api.get("/posts"));
    expect(err).toBeInstanceOf(ApiError);
    expect(err.code).toBe("NETWORK_ERROR");
  });

  it("refreshes once on 401 and retries the original request", async () => {
    fetchMock
      .mockResolvedValueOnce(json(401, { code: "UNAUTHENTICATED", detail: "x" }))
      .mockResolvedValueOnce(json(204)) // POST /auth/refresh
      .mockResolvedValueOnce(json(200, { ok: true }));
    await expect(api.get("/users/me")).resolves.toEqual({ ok: true });
    expect(fetchMock.mock.calls.map((c) => c[0])).toEqual([
      "/api/v1/users/me",
      "/api/v1/auth/refresh",
      "/api/v1/users/me",
    ]);
  });

  it("shares one refresh call between concurrent 401s", async () => {
    let refreshCalls = 0;
    const seen = new Set<string>();
    fetchMock.mockImplementation(async (url: string) => {
      if (url === "/api/v1/auth/refresh") {
        refreshCalls++;
        return json(204);
      }
      if (!seen.has(url)) {
        seen.add(url);
        return json(401, { code: "UNAUTHENTICATED", detail: "x" });
      }
      return json(200, { url });
    });
    await Promise.all([api.get("/a"), api.get("/b"), api.get("/c")]);
    expect(refreshCalls).toBe(1);
  });

  it("signals session expiry when refresh fails", async () => {
    const expired = vi.fn();
    setSessionExpiredHandler(expired);
    fetchMock
      .mockResolvedValueOnce(json(401, { code: "UNAUTHENTICATED", detail: "x" }))
      .mockResolvedValueOnce(json(401, { code: "UNAUTHENTICATED", detail: "x" }));
    const err = await failure(api.get("/users/me"));
    expect(err.status).toBe(401);
    expect(expired).toHaveBeenCalledTimes(1);
  });

  it("never tries to refresh when login itself returns 401", async () => {
    fetchMock.mockResolvedValue(json(401, { code: "UNAUTHENTICATED", detail: "Bad credentials" }));
    await api.post("/auth/login", {}).catch(() => undefined);
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });
});
