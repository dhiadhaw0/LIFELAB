import { expect, test, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { uniqueEmail } from "./mail";
import { signUpAndLogIn } from "./session";

test.skip(!process.env.E2E_BACKEND, "needs backend + Mailpit running (set E2E_BACKEND=1)");

async function addGoal(page: Page, title: string) {
  const main = page.getByRole("main");
  await page.goto("/grow/goals");
  await main.getByRole("button", { name: "New goal" }).click();
  await main.getByLabel("Goal", { exact: true }).fill(title);
  await main.getByRole("button", { name: "Add goal" }).click();
  await expect(page).toHaveURL(/\/grow\/goals\/[0-9a-f-]{36}$/);
}

async function addExperience(page: Page, title: string, location: string) {
  const main = page.getByRole("main");
  await page.goto("/explore/new");
  await main.getByLabel("Title", { exact: true }).fill(title);
  await main.getByLabel("Location").fill(location);
  await main.getByRole("button", { name: "Save experience" }).click();
  await expect(page).toHaveURL(/\/explore\/[0-9a-f-]{36}$/);
}

test("search finds your own things across modules, marks the words, and keeps the query in the address", async ({ page, request, browser, baseURL }) => {
  const word = `quokka${randomUUID().slice(0, 6)}`;
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  await addGoal(page, `Photograph a ${word}`);
  await addExperience(page, "Rottnest Island", `Home of the ${word}`);

  await page.goto("/search");
  await expect(main.getByText("What are you looking for?")).toBeVisible();
  await main.getByLabel("Search", { exact: true }).fill(word);
  await expect(page).toHaveURL(new RegExp(`/search\\?q=${word}$`));
  await expect(main.getByRole("status")).toContainText("2 results");
  const goal = main.getByRole("link", { name: `Photograph a ${word}` });
  await expect(goal).toBeVisible();
  await expect(goal.locator("mark")).toHaveText(word);
  await expect(main.getByText("Home of the", { exact: false })).toBeVisible();

  // narrowing to one part of LIFELAB
  await main.getByRole("tab", { name: "Grow" }).click();
  await expect(main.getByRole("status")).toContainText("1 result");
  await expect(main.getByRole("link", { name: "Rottnest Island" })).toHaveCount(0);
  await goal.click();
  await expect(page).toHaveURL(/\/grow\/goals\/[0-9a-f-]{36}$/);

  // the address is enough to search again, and every word has to match
  await page.goto(`/search?q=${word}+nonexistentword`);
  await expect(main.getByText("Nothing found")).toBeVisible();
  await page.goto(`/search?q=${word}`);
  await expect(main.getByRole("status")).toContainText("2 results");

  // somebody else finds nothing of it
  const other = await browser.newContext({ baseURL });
  const op = await other.newPage();
  await signUpAndLogIn(op, request, uniqueEmail(), "Bob Builder");
  await op.goto(`/search?q=${word}`);
  await expect(op.getByRole("main").getByText("Nothing found")).toBeVisible();
  await other.close();
});

test("statistics count your own data and show the year", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  await page.goto("/stats");
  await expect(main.getByRole("heading", { level: 1, name: "Your numbers" })).toBeVisible();
  const grow = main.getByRole("region", { name: "Grow" });
  await expect(grow.getByText("Goals in progress")).toBeVisible();
  await expect(grow.locator("div", { hasText: /^0Goals in progress$/ })).toBeVisible();

  await addGoal(page, "Run a 5k");
  await page.goto("/stats");
  await expect(grow.locator("div", { hasText: /^1Goals in progress$/ })).toBeVisible();
  await expect(main.getByRole("region", { name: "Your year in milestones" })).toBeVisible();
  await main.getByRole("button", { name: "Previous year" }).click();
  await expect(main.getByRole("figure", { name: /Milestones per month in/ })).toBeVisible();
});
