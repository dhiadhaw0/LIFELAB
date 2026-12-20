import { expect, type APIRequestContext, type Page } from "@playwright/test";
import { linkFrom, waitForMail } from "./mail";

export const PASSWORD = "correct-horse-9";

/** A valid 1x1 PNG. */
export const PNG = Buffer.from(
  "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==",
  "base64",
);

export async function logIn(page: Page, email: string, password = PASSWORD) {
  await page.goto("/login");
  await page.getByLabel("E-mail").fill(email);
  await page.getByLabel("Password").fill(password);
  await page.getByRole("button", { name: "Log in" }).click();
}

/** Registers a new user, confirms the e-mail through Mailpit and logs in. */
export async function signUpAndLogIn(page: Page, request: APIRequestContext, email: string, name: string) {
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
