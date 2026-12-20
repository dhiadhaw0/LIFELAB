import { expect, test } from "@playwright/test";

test("landing page presents the product and links into the workspace", async ({ page }) => {
  await page.goto("/");
  await expect(page.getByRole("heading", { level: 1 })).toContainText("living");
  await page.getByRole("link", { name: /start your journey/i }).click();
  await expect(page).toHaveURL(/\/dashboard$/);
});

test("dashboard asks what to do today and offers all five shortcuts", async ({ page }) => {
  await page.goto("/dashboard");
  await expect(page.getByRole("heading", { name: "What would you like to do today?" })).toBeVisible();
  const quick = page.getByRole("region", { name: "Quick actions" });
  for (const name of ["Write", "Read", "Create", "Explore", "Reflect"]) {
    await expect(quick.getByRole("link", { name: new RegExp(`^${name}`) })).toBeVisible();
  }
});

test("navigation reaches a module and marks it current", async ({ page, isMobile }) => {
  await page.goto("/dashboard");
  if (isMobile) {
    await page.getByRole("button", { name: "More" }).click();
    await page.getByRole("dialog").getByRole("link", { name: "My Life Journey" }).click();
  } else {
    await page.getByRole("navigation", { name: "Main" }).getByRole("link", { name: "My Life Journey" }).click();
  }
  await expect(page).toHaveURL(/\/journey$/);
  await expect(page.getByRole("heading", { level: 1, name: "My Life Journey" })).toBeVisible();
});

test("api proxy returns the standard problem body for anonymous callers", async ({ request }) => {
  test.skip(!process.env.E2E_BACKEND, "needs the Spring Boot backend running (set E2E_BACKEND=1)");
  const res = await request.get("/api/v1/users/me");
  expect(res.status()).toBe(401);
  expect((await res.json()).code).toBe("UNAUTHENTICATED");
});

test("capture screenshots", async ({ page }, info) => {
  test.skip(!process.env.E2E_SCREENSHOTS, "set E2E_SCREENSHOTS=<dir> to capture");
  for (const [name, url] of [["landing", "/"], ["dashboard", "/dashboard"], ["write", "/write"]] as const) {
    await page.goto(url);
    await page.screenshot({ path: `${process.env.E2E_SCREENSHOTS}/${name}-${info.project.name}.png`, fullPage: true });
  }
});
