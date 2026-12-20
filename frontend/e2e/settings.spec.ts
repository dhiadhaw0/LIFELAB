import { expect, test, type Page } from "@playwright/test";
import { linkFrom, uniqueEmail, waitForMail } from "./mail";

test.skip(!process.env.E2E_BACKEND, "needs backend + Mailpit running (set E2E_BACKEND=1)");

const PASSWORD = "correct-horse-9";
/** A valid 1x1 PNG. */
const PNG = Buffer.from(
  "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==",
  "base64",
);

async function signUpAndLogIn(page: Page, request: Parameters<typeof waitForMail>[0], email: string, name: string) {
  await page.goto("/register");
  await page.getByLabel("Name").fill(name);
  await page.getByLabel("E-mail").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(PASSWORD);
  await page.getByLabel("Confirm password").fill(PASSWORD);
  await page.getByRole("button", { name: "Create account" }).click();
  await page.goto(linkFrom(await waitForMail(request, email, "Confirm")));
  await expect(page.getByText("Your e-mail is confirmed")).toBeVisible();
  await logIn(page, email);
  await expect(page).toHaveURL(/\/dashboard$/);
}

async function logIn(page: Page, email: string, password = PASSWORD) {
  await page.goto("/login");
  await page.getByLabel("E-mail").fill(email);
  await page.getByLabel("Password").fill(password);
  await page.getByRole("button", { name: "Log in" }).click();
}

test("profile: edit name and bio, see them on the dashboard, and keep them after reload", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  await expect(page.getByText("Add a short bio")).toBeVisible();

  await page.goto("/settings");
  await page.getByLabel("Display name").fill("Ada Byron");
  await page.getByLabel("Bio").fill("First programmer.");
  await page.getByRole("button", { name: "Save profile" }).click();
  await expect(page.getByText("Profile saved.")).toBeVisible();

  await page.goto("/dashboard");
  await expect(page.getByRole("main").getByText("Ada Byron", { exact: true })).toBeVisible();
  await expect(page.getByText("First programmer.")).toBeVisible();
  await expect(page.getByText("Welcome back, Ada")).toBeVisible();

  await page.reload();
  await expect(page.getByText("First programmer.")).toBeVisible();
});

test("profile: invalid input is caught in the form", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Grace Hopper");
  await page.goto("/settings");
  await page.getByLabel("Display name").fill("G");
  await page.getByRole("button", { name: "Save profile" }).click();
  await expect(page.getByText("Use at least 2 characters")).toBeVisible();
});

test("avatar: upload shows the image publicly, bad files are refused, removal restores the initial", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Katherine Johnson");
  await page.goto("/settings");

  const chooser = page.getByLabel("Profile photo file");
  await chooser.setInputFiles({ name: "notes.txt", mimeType: "text/plain", buffer: Buffer.from("hello") });
  await expect(page.getByRole("main").getByRole("alert")).toContainText("JPEG or PNG");

  await chooser.setInputFiles({ name: "me.png", mimeType: "image/png", buffer: PNG });
  const img = page.getByRole("main").locator('[data-slot="avatar-image"]').first();
  await expect(img).toBeVisible();
  // The local preview (blob:) is swapped for the stored, re-encoded image once the upload completes.
  await expect(img).toHaveAttribute("src", /^\/api\/v1\/files\/[0-9a-f-]{36}$/);
  const src = (await img.getAttribute("src"))!;

  // The avatar is public: a request with no cookies can fetch it.
  const anonymous = await page.context().browser()!.newContext({ baseURL: page.url() });
  const res = await anonymous.request.get(new URL(src, page.url()).toString());
  expect(res.status()).toBe(200);
  expect(res.headers()["content-type"]).toBe("image/png");
  await anonymous.close();

  await page.reload();
  await expect(page.getByRole("main").locator('[data-slot="avatar-image"]').first()).toBeVisible();

  await page.getByRole("button", { name: /Remove/ }).click();
  await expect(page.getByRole("main").locator('[data-slot="avatar-image"]')).toHaveCount(0);
  await expect(page.getByRole("button", { name: "Upload photo" })).toBeVisible();
  expect((await request.get(new URL(src, page.url()).toString())).status()).toBe(404);
});

test("password: wrong current password is flagged, a change signs in with the new one only", async ({ page, request }) => {
  const email = uniqueEmail();
  await signUpAndLogIn(page, request, email, "Margaret Hamilton");
  await page.goto("/settings");

  await page.getByLabel("Current password").fill("not-my-password-1");
  await page.getByLabel("New password", { exact: true }).fill("a-brand-new-pass-7");
  await page.getByLabel("Confirm new password").fill("a-brand-new-pass-7");
  await page.getByRole("button", { name: "Change password" }).click();
  await expect(page.getByText("That is not your current password")).toBeVisible();
  // a 400 must not look like an expired session
  await expect(page).toHaveURL(/\/settings$/);

  await page.getByLabel("Current password").fill(PASSWORD);
  await page.getByRole("button", { name: "Change password" }).click();
  await expect(page.getByText(/Password updated/)).toBeVisible();
  await expect(page).toHaveURL(/\/settings$/); // this device stays signed in

  await page.context().clearCookies();
  await logIn(page, email, PASSWORD);
  await expect(page.getByRole("main").getByRole("alert")).toContainText("Invalid email or password");
  await logIn(page, email, "a-brand-new-pass-7");
  await expect(page).toHaveURL(/\/dashboard$/);
});

test("account deletion: needs the password, then the account is gone", async ({ page, request }) => {
  const email = uniqueEmail();
  await signUpAndLogIn(page, request, email, "Alan Turing");
  await page.goto("/settings");

  await page.getByRole("button", { name: /Delete my account/ }).click();
  await page.getByLabel("Confirm with your password").fill("not-my-password-1");
  await page.getByRole("button", { name: "Permanently delete account" }).click();
  await expect(page.getByText("That is not your password")).toBeVisible();
  await expect(page).toHaveURL(/\/settings$/);

  await page.getByLabel("Confirm with your password").fill(PASSWORD);
  await page.getByRole("button", { name: "Permanently delete account" }).click();
  await expect(page).toHaveURL(/\/login\?deleted=1$/);
  await expect(page.getByText("Your account has been deleted.")).toBeVisible();

  await logIn(page, email);
  await expect(page.getByRole("main").getByRole("alert")).toContainText("Invalid email or password");
  await page.goto("/dashboard");
  await expect(page).toHaveURL(/\/login\?next=%2Fdashboard$/);
});
