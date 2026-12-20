import { ApiError, NETWORK_ERROR_CODE, type FieldError } from "./errors";

/**
 * The one place that talks HTTP to the Spring Boot API.
 *  - same-origin `/api/v1/*` (proxied by Next.js, see next.config.ts) so HttpOnly cookies are first-party
 *  - tokens live in HttpOnly cookies: nothing sensitive is ever read or stored by JavaScript
 *  - CSRF: echoes the readable XSRF-TOKEN cookie in X-XSRF-TOKEN on state-changing requests
 *  - a 401 triggers exactly one shared refresh attempt, then the original request is retried once
 */

const API_PREFIX = "/api/v1";
const REFRESH_PATH = "/auth/refresh";
/** Auth endpoints whose 401 means "wrong credentials", not "session expired". */
const NO_REFRESH_PATHS = new Set(["/auth/login", "/auth/register", REFRESH_PATH, "/auth/logout"]);

type Query = Record<string, string | number | boolean | null | undefined>;

export type RequestOptions = {
  query?: Query;
  body?: unknown;
  signal?: AbortSignal;
};

type Method = "GET" | "POST" | "PUT" | "PATCH" | "DELETE";

let onSessionExpired: (() => void) | null = null;
let refreshInFlight: Promise<boolean> | null = null;
let csrfInFlight: Promise<void> | null = null;

/** Register a callback (e.g. redirect to /login) fired when the session cannot be refreshed. */
export function setSessionExpiredHandler(handler: (() => void) | null) {
  onSessionExpired = handler;
}

function readCookie(name: string): string | null {
  if (typeof document === "undefined") return null;
  const match = document.cookie.split("; ").find((c) => c.startsWith(`${name}=`));
  return match ? decodeURIComponent(match.slice(name.length + 1)) : null;
}

/**
 * The server issues the XSRF-TOKEN cookie on every response, so it normally exists already. If a
 * state-changing call is the very first request (cookie missing), fetch one before sending it.
 */
function ensureCsrfCookie(): Promise<void> {
  if (typeof document === "undefined" || readCookie("XSRF-TOKEN")) return Promise.resolve();
  csrfInFlight ??= fetch(`${API_PREFIX}/auth/csrf`, { credentials: "include" })
    .then(() => undefined)
    .catch(() => undefined)
    .finally(() => {
      csrfInFlight = null;
    });
  return csrfInFlight;
}

function buildUrl(path: string, query?: Query) {
  const url = `${API_PREFIX}${path}`;
  if (!query) return url;
  const params = new URLSearchParams();
  for (const [k, v] of Object.entries(query)) {
    if (v !== undefined && v !== null && v !== "") params.set(k, String(v));
  }
  const qs = params.toString();
  return qs ? `${url}?${qs}` : url;
}

async function send(method: Method, path: string, opts: RequestOptions): Promise<Response> {
  const headers: Record<string, string> = { Accept: "application/json" };
  let body: BodyInit | undefined;

  if (opts.body instanceof FormData) {
    body = opts.body; // the browser sets the multipart boundary
  } else if (opts.body !== undefined) {
    headers["Content-Type"] = "application/json";
    body = JSON.stringify(opts.body);
  }

  if (method !== "GET") {
    await ensureCsrfCookie();
    const csrf = readCookie("XSRF-TOKEN");
    if (csrf) headers["X-XSRF-TOKEN"] = csrf;
  }

  try {
    return await fetch(buildUrl(path, opts.query), {
      method,
      headers,
      body,
      credentials: "include",
      signal: opts.signal,
    });
  } catch (cause) {
    if (cause instanceof DOMException && cause.name === "AbortError") throw cause;
    throw new ApiError({
      status: 0,
      code: NETWORK_ERROR_CODE,
      message: "Cannot reach the server. Check your connection and try again.",
    });
  }
}

async function toApiError(res: Response): Promise<ApiError> {
  let problem: { code?: string; detail?: string; errors?: FieldError[] } = {};
  try {
    problem = await res.json();
  } catch {
    /* non-JSON error body (proxy error page, etc.) */
  }
  return new ApiError({
    status: res.status,
    code: problem.code ?? "UNKNOWN_ERROR",
    message: problem.detail ?? `Request failed (${res.status})`,
    fieldErrors: problem.errors,
  });
}

/** Single-flight: concurrent 401s share one refresh call instead of racing token rotation. */
function refreshSession(): Promise<boolean> {
  refreshInFlight ??= send("POST", REFRESH_PATH, {})
    .then((res) => res.ok)
    .catch(() => false)
    .finally(() => {
      refreshInFlight = null;
    });
  return refreshInFlight;
}

async function request<T>(method: Method, path: string, opts: RequestOptions = {}): Promise<T> {
  let res = await send(method, path, opts);

  if (res.status === 401 && !NO_REFRESH_PATHS.has(path)) {
    if (await refreshSession()) {
      res = await send(method, path, opts);
    } else {
      onSessionExpired?.();
    }
  }

  if (!res.ok) throw await toApiError(res);
  // 204 and bodiless 2xx (e.g. 202 Accepted) carry no JSON; parsing them would throw.
  const text = res.status === 204 ? "" : await res.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

export const api = {
  get: <T>(path: string, opts?: Omit<RequestOptions, "body">) => request<T>("GET", path, opts),
  post: <T>(path: string, body?: unknown, opts?: Omit<RequestOptions, "body">) =>
    request<T>("POST", path, { ...opts, body }),
  put: <T>(path: string, body?: unknown, opts?: Omit<RequestOptions, "body">) =>
    request<T>("PUT", path, { ...opts, body }),
  patch: <T>(path: string, body?: unknown, opts?: Omit<RequestOptions, "body">) =>
    request<T>("PATCH", path, { ...opts, body }),
  delete: <T = void>(path: string, body?: unknown, opts?: Omit<RequestOptions, "body">) =>
    request<T>("DELETE", path, { ...opts, body }),
};

/** Test helper: reset module state between tests. */
export function __resetApiClientForTests() {
  refreshInFlight = null;
  csrfInFlight = null;
  onSessionExpired = null;
}
