import { expect, test } from "@playwright/test";

// These tests need no backend.
test("landing page presents the product and links to sign-up", async ({ page }) => {
  await page.goto("/");
  await expect(page.getByRole("heading", { level: 1 })).toContainText("living");
  await page.getByRole("link", { name: /start your journey/i }).click();
  await expect(page).toHaveURL(/\/register$/);
  await expect(page.getByRole("heading", { name: "Create your account" })).toBeVisible();
});

test("login form validates on the client before sending anything", async ({ page }) => {
  await page.goto("/login");
  await page.getByRole("button", { name: "Log in" }).click();
  await expect(page.getByText("Enter your e-mail address")).toBeVisible();
  await expect(page.getByText("Enter your password")).toBeVisible();
});

test("register form enforces the password policy and confirmation", async ({ page }) => {
  await page.goto("/register");
  await page.getByLabel("Name").fill("Ada");
  await page.getByLabel("E-mail").fill("ada@example.com");
  await page.getByLabel("Password", { exact: true }).fill("short");
  await page.getByLabel("Confirm password").fill("different");
  await page.getByRole("button", { name: "Create account" }).click();
  await expect(page.getByText("Use at least 10 characters")).toBeVisible();
  await expect(page.getByText("Passwords do not match")).toBeVisible();
});

test("api proxy returns the standard problem body for anonymous callers", async ({ request }) => {
  test.skip(!process.env.E2E_BACKEND, "needs the Spring Boot backend running (set E2E_BACKEND=1)");
  const res = await request.get("/api/v1/users/me");
  expect(res.status()).toBe(401);
  expect((await res.json()).code).toBe("UNAUTHENTICATED");
});

test("capture screenshots", async ({ page }, info) => {
  test.skip(!process.env.E2E_SCREENSHOTS, "set E2E_SCREENSHOTS=<dir> to capture");
  for (const [name, url] of [["login", "/login"], ["register", "/register"]] as const) {
    await page.goto(url);
    await page.screenshot({ path: `${process.env.E2E_SCREENSHOTS}/${name}-${info.project.name}.png`, fullPage: true });
  }
});
