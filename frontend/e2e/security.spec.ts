import { expect, test, type Page } from "@playwright/test";
import { uniqueEmail } from "./mail";
import { signUpAndLogIn } from "./session";

test.skip(!process.env.E2E_BACKEND, "needs backend + Mailpit running (set E2E_BACKEND=1)");

const ROUTES = [
  "/dashboard",
  "/write",
  "/read",
  "/create",
  "/explore",
  "/grow",
  "/grow/goals",
  "/grow/habits",
  "/grow/journal",
  "/grow/mood",
  "/inspire",
  "/inspire/challenges",
  "/assistant",
  "/connect",
  "/connect/people",
  "/journey",
  "/search?q=test",
  "/stats",
  "/settings",
];

function watchCsp(page: Page) {
  const problems: string[] = [];
  page.on("console", (m) => {
    if (/content security policy/i.test(m.text())) problems.push(m.text());
  });
  page.on("pageerror", (e) => {
    if (/content security policy/i.test(e.message)) problems.push(e.message);
  });
  return problems;
}

test("every page loads under the Content-Security-Policy without a single violation", async ({ page, request }) => {
  const problems = watchCsp(page);
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  for (const route of ROUTES) {
    const response = await page.goto(route);
    expect(response?.status(), route).toBeLessThan(400);
    await expect(page.getByRole("main")).toBeVisible();
    await page.waitForTimeout(150);
  }
  expect(problems).toEqual([]);
});

test("pages are served with the hardening headers, and the policy forbids framing and other origins", async ({ page, request }) => {
  const res = await request.get("/");
  const h = res.headers();
  expect(h["x-content-type-options"]).toBe("nosniff");
  expect(h["x-frame-options"]).toBe("DENY");
  expect(h["referrer-policy"]).toBe("strict-origin-when-cross-origin");
  expect(h["x-powered-by"]).toBeUndefined();
  const csp = h["content-security-policy"];
  expect(csp).toContain("default-src 'self'");
  expect(csp).toContain("frame-ancestors 'none'");
  expect(csp).toContain("object-src 'none'");
  expect(csp).toContain("base-uri 'self'");
  expect(csp).not.toMatch(/https?:\/\//);

  // an injected inline handler or foreign script does not run: nothing external is allowed to load
  await page.goto("/");
  const blocked = await page.evaluate(
    () =>
      new Promise<boolean>((resolve) => {
        document.addEventListener("securitypolicyviolation", () => resolve(true), { once: true });
        const s = document.createElement("script");
        s.src = "https://example.com/x.js";
        document.head.appendChild(s);
        setTimeout(() => resolve(false), 1500);
      }),
  );
  expect(blocked).toBe(true);
});

test("the session cookies are HttpOnly and SameSite, and the refresh cookie only travels to the auth endpoints", async ({ page, request, context }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const cookies = await context.cookies();
  const access = cookies.find((c) => c.name === "lifelab_access");
  const refresh = cookies.find((c) => c.name === "lifelab_refresh");
  expect(access?.httpOnly).toBe(true);
  expect(refresh?.httpOnly).toBe(true);
  expect(access?.sameSite).toBe("Lax");
  expect(refresh?.sameSite).toBe("Strict");
  expect(refresh?.path).toBe("/api/v1/auth"); // never sent to any other endpoint
  // the page's own scripts cannot read either session cookie
  const visible = await page.evaluate(() => document.cookie);
  expect(visible).not.toContain("lifelab_access");
  expect(visible).not.toContain("lifelab_refresh");
});

test("a state-changing call without the CSRF header is refused even with a valid session", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const status = await page.evaluate(async () => {
    const r = await fetch("/api/v1/ideas", {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify({ title: "no token" }),
    });
    return r.status;
  });
  expect(status).toBe(403);
});
