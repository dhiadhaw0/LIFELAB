import { expect, test, type Page } from "@playwright/test";
import { linkFrom, uniqueEmail, waitForMail } from "./mail";

test.skip(!process.env.E2E_BACKEND, "needs backend + Mailpit running (set E2E_BACKEND=1)");

const PASSWORD = "correct-horse-9";

async function logOut(page: Page, isMobile: boolean) {
  if (isMobile) await page.getByRole("button", { name: "More" }).click();
  await page.getByRole("button", { name: "Log out" }).click();
  await expect(page).toHaveURL(/\/login$/);
}

async function signUpAndConfirm(page: Page, request: Parameters<typeof waitForMail>[0], email: string, name: string) {
  await page.goto("/register");
  await page.getByLabel("Name").fill(name);
  await page.getByLabel("E-mail").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(PASSWORD);
  await page.getByLabel("Confirm password").fill(PASSWORD);
  await page.getByRole("button", { name: "Create account" }).click();
  await expect(page.getByRole("heading", { name: "Check your inbox" })).toBeVisible();

  const link = linkFrom(await waitForMail(request, email, "Confirm"));
  await page.goto(link);
  await expect(page.getByText("Your e-mail is confirmed")).toBeVisible();
}

async function logIn(page: Page, email: string, password = PASSWORD) {
  await page.goto("/login");
  await page.getByLabel("E-mail").fill(email);
  await page.getByLabel("Password").fill(password);
  await page.getByRole("button", { name: "Log in" }).click();
}

test("signed-out visitors are sent to log in and returned afterwards", async ({ page, request }) => {
  const email = uniqueEmail();
  await signUpAndConfirm(page, request, email, "Grace Hopper");

  await page.goto("/write");
  await expect(page).toHaveURL(/\/login\?next=%2Fwrite$/);

  await page.getByLabel("E-mail").fill(email);
  await page.getByLabel("Password").fill(PASSWORD);
  await page.getByRole("button", { name: "Log in" }).click();
  await expect(page).toHaveURL(/\/write$/);
  await expect(page.getByRole("heading", { level: 1, name: "Your writing" })).toBeVisible();
});

test("full journey: register, confirm, log in, stay signed in on reload, log out", async ({ page, request, isMobile }, info) => {
  const email = uniqueEmail();
  await signUpAndConfirm(page, request, email, "Ada Lovelace");

  await logIn(page, email);
  await expect(page).toHaveURL(/\/dashboard$/);
  await expect(page.getByText("Welcome back, Ada")).toBeVisible();

  if (process.env.E2E_SCREENSHOTS) {
    await page.screenshot({ path: `${process.env.E2E_SCREENSHOTS}/auth-dashboard-${info.project.name}.png` });
  }

  // the session survives a full reload (HttpOnly cookies, no JS-held token)
  await page.reload();
  await expect(page.getByText("Welcome back, Ada")).toBeVisible();
  const cookies = await page.context().cookies();
  const access = cookies.find((c) => c.name === "lifelab_access");
  expect(access?.httpOnly).toBe(true);
  expect(await page.evaluate(() => document.cookie)).not.toContain("lifelab_access");
  expect(await page.evaluate(() => JSON.stringify(localStorage) + JSON.stringify(sessionStorage))).not.toMatch(/eyJ/);

  await logOut(page, isMobile);
  await page.goto("/dashboard");
  await expect(page).toHaveURL(/\/login\?next=%2Fdashboard$/);
});

test("session silently refreshes when the access token has expired", async ({ page, request }) => {
  const email = uniqueEmail();
  await signUpAndConfirm(page, request, email, "Katherine Johnson");
  await logIn(page, email);
  await expect(page).toHaveURL(/\/dashboard$/);

  // Let the dashboard finish loading first: a request still in flight when the cookie is dropped would refresh the
  // session from the old page at the same moment as the reload, and two refreshes with one token count as token reuse.
  await expect(page.getByText("Welcome back, Katherine")).toBeVisible();
  await expect(page.getByText("Nothing from others yet")).toBeVisible(); // the last cards to load
  await expect(page.getByText("Meaningful moments will gather on your journey.")).toBeVisible();
  await page.waitForTimeout(500);

  // Simulate the 15-minute access token expiring: drop only that cookie, keep the refresh cookie.
  const all = await page.context().cookies();
  await page.context().clearCookies();
  await page.context().addCookies(all.filter((c) => c.name !== "lifelab_access"));

  await page.reload();
  await expect(page.getByText("Welcome back, Katherine")).toBeVisible();
  const after = await page.context().cookies();
  expect(after.find((c) => c.name === "lifelab_access")).toBeDefined(); // re-issued by /auth/refresh
});

test("wrong password shows a generic error and keeps the user on the page", async ({ page, request }) => {
  const email = uniqueEmail();
  await signUpAndConfirm(page, request, email, "Alan Turing");
  await logIn(page, email, "wrong-password-1");
  await expect(page.getByRole("main").getByRole("alert")).toContainText("Invalid email or password");
  await expect(page).toHaveURL(/\/login$/);
});

test("unconfirmed accounts cannot log in and can request a new link", async ({ page, request }) => {
  const email = uniqueEmail();
  await page.goto("/register");
  await page.getByLabel("Name").fill("Pending Person");
  await page.getByLabel("E-mail").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(PASSWORD);
  await page.getByLabel("Confirm password").fill(PASSWORD);
  await page.getByRole("button", { name: "Create account" }).click();
  await expect(page.getByRole("heading", { name: "Check your inbox" })).toBeVisible();

  await logIn(page, email);
  await expect(page.getByRole("main").getByRole("alert")).toContainText("verify your e-mail");
  await page.getByRole("button", { name: "Resend confirmation e-mail" }).click();
  await expect(page.getByRole("main").getByRole("alert")).toContainText("We sent you a new link");
  expect(linkFrom(await waitForMail(request, email, "Confirm"))).toContain("verify-email?token=");
});

test("forgot password: reset link sets a new password and the old one stops working", async ({ page, request }) => {
  const email = uniqueEmail();
  await signUpAndConfirm(page, request, email, "Margaret Hamilton");

  await page.goto("/forgot-password");
  await page.getByLabel("E-mail").fill(email);
  await page.getByRole("button", { name: "Send reset link" }).click();
  await expect(page.getByText("a reset link is on its way")).toBeVisible();

  await page.goto(linkFrom(await waitForMail(request, email, "Reset")));
  await page.getByLabel("New password", { exact: true }).fill("a-brand-new-pass-7");
  await page.getByLabel("Confirm new password").fill("a-brand-new-pass-7");
  await page.getByRole("button", { name: "Update password" }).click();
  await expect(page).toHaveURL(/\/login\?reset=1$/);
  await expect(page.getByText("Password updated")).toBeVisible();

  await logIn(page, email, PASSWORD);
  await expect(page.getByRole("main").getByRole("alert")).toContainText("Invalid email or password");
  await logIn(page, email, "a-brand-new-pass-7");
  await expect(page).toHaveURL(/\/dashboard$/);
});

test("an already-used confirmation link is reported as invalid", async ({ page, request }) => {
  const email = uniqueEmail();
  await signUpAndConfirm(page, request, email, "Used Link");
  await page.goto(linkFrom(await waitForMail(request, email, "Confirm")));
  await expect(page.getByRole("main").getByRole("alert")).toContainText("invalid or has expired");
});
