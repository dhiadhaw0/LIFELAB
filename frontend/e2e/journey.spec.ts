import { expect, test, type Page } from "@playwright/test";
import { uniqueEmail } from "./mail";
import { signUpAndLogIn } from "./session";

test.skip(!process.env.E2E_BACKEND, "needs backend + Mailpit running (set E2E_BACKEND=1)");

async function addMoment(page: Page, title: string, date: string, note?: string) {
  const main = page.getByRole("main");
  await page.goto("/journey");
  await main.getByRole("button", { name: "Add a moment" }).click();
  const form = main.getByRole("region", { name: "New moment" });
  await form.getByLabel("What happened").fill(title);
  await form.getByLabel("Day").fill(date);
  if (note) await form.getByLabel("A few words about it (optional)").fill(note);
  await form.getByRole("button", { name: "Add to my timeline" }).click();
  await expect(main.getByRole("region", { name: "New moment" })).toHaveCount(0);
}

/** Creates a goal and opens it; returns its page url. */
async function addGoal(page: Page, title: string) {
  const main = page.getByRole("main");
  await page.goto("/grow/goals");
  await main.getByRole("button", { name: "New goal" }).click();
  await main.getByLabel("Goal", { exact: true }).fill(title);
  await main.getByRole("button", { name: "Add goal" }).click();
  await expect(page).toHaveURL(/\/grow\/goals\/[0-9a-f-]{36}$/);
  return page.url();
}

test("the timeline gathers milestones from other modules and the moments you add yourself", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");

  await page.goto("/journey");
  await expect(main.getByRole("heading", { level: 1, name: "Timeline" })).toBeVisible();
  await expect(main.getByText("Your timeline starts here")).toBeVisible();

  await addMoment(page, "Moved to Lisbon", "2024-03-01", "New city, new start");
  const march = main.getByRole("region", { name: "March 2024" });
  await expect(march.getByRole("heading", { name: "Moved to Lisbon" })).toBeVisible();
  await expect(march.getByText("New city, new start")).toBeVisible();
  await expect(march.getByText("Life moment")).toBeVisible();

  // achieving a goal in Grow puts it on the timeline by itself
  const goalUrl = await addGoal(page, "Run a 5k");
  await page.getByRole("main").getByRole("region", { name: "Progress" }).getByLabel("Status").selectOption({ label: "Achieved" });
  await expect(main.getByRole("region", { name: "Progress" }).getByLabel("Status")).toHaveValue("ACHIEVED");

  await page.goto("/journey");
  const goal = main.getByRole("link", { name: "Run a 5k" });
  await expect(goal).toBeVisible();
  await expect(main.getByText("Goal achieved")).toBeVisible();
  await expect(goal).toHaveAttribute("href", new URL(goalUrl).pathname);

  // a small win written in the Grow journal too, but reflections stay in Grow
  await page.goto("/grow/journal");
  for (const [kind, text] of [["Achievement", "Cooked for friends"], ["Reflection", "A very private thought"]] as const) {
    await main.getByRole("button", { name: "New entry" }).click();
    const form = main.getByRole("region", { name: "New entry" });
    await form.getByLabel("Kind").selectOption({ label: kind });
    await form.getByLabel("Entry").fill(text);
    await form.getByRole("button", { name: "Save entry" }).click();
    await expect(main.getByRole("list", { name: "Entries" }).getByText(text)).toBeVisible();
  }
  await page.goto("/journey");
  await expect(main.getByText("Cooked for friends")).toBeVisible();
  await expect(main.getByText("A very private thought")).toHaveCount(0);

  // filters
  await main.getByRole("tab", { name: "My moments" }).click();
  await expect(main.getByRole("heading", { name: "Moved to Lisbon" })).toBeVisible();
  await expect(main.getByRole("link", { name: "Run a 5k" })).toHaveCount(0);
  await main.getByRole("tab", { name: "Grow" }).click();
  await expect(main.getByRole("link", { name: "Run a 5k" })).toBeVisible();
  await expect(main.getByRole("heading", { name: "Moved to Lisbon" })).toHaveCount(0);
  await main.getByRole("tab", { name: "Everything" }).click();
  await main.getByLabel("Year").selectOption("2024");
  await expect(main.getByRole("heading", { name: "Moved to Lisbon" })).toBeVisible();
  await expect(main.getByRole("link", { name: "Run a 5k" })).toHaveCount(0);
  await main.getByLabel("Year").selectOption({ label: "All years" });

  // edit and delete only on what you wrote yourself
  const item = main.getByRole("listitem").filter({ hasText: "Moved to Lisbon" });
  await item.getByRole("button", { name: /Edit/ }).click();
  await main.getByLabel("What happened").fill("Moved to Porto");
  await main.getByRole("button", { name: "Save changes" }).click();
  await expect(main.getByRole("heading", { name: "Moved to Porto" })).toBeVisible();
  await expect(main.getByRole("listitem").filter({ hasText: "Run a 5k" }).getByRole("button", { name: /Edit|Delete/ })).toHaveCount(0);

  const porto = main.getByRole("listitem").filter({ hasText: "Moved to Porto" });
  await porto.getByRole("button", { name: "Delete" }).click();
  await porto.getByRole("button", { name: "Yes, delete this moment" }).click();
  await expect(main.getByRole("heading", { name: "Moved to Porto" })).toHaveCount(0);

  // the timeline follows the goal: back to "In focus" and it is gone
  await page.goto(goalUrl);
  await main.getByRole("region", { name: "Progress" }).getByLabel("Status").selectOption({ label: "In focus" });
  await expect(main.getByRole("region", { name: "Progress" }).getByLabel("Status")).toHaveValue("ACTIVE");
  await page.goto("/journey");
  await expect(main.getByRole("link", { name: "Run a 5k" })).toHaveCount(0);
});

test("a visited experience appears on the timeline on its own", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");

  await page.goto("/explore/new");
  await main.getByLabel("Title", { exact: true }).fill("Lisbon trip");
  await main.getByLabel("Status").selectOption({ label: "Visited" });
  await main.getByLabel("Location").fill("Lisbon, Portugal");
  await main.getByLabel("Start date").fill("2025-07-01");
  await main.getByLabel("End date").fill("2025-07-05");
  await main.getByRole("button", { name: "Save experience" }).click();
  await expect(page).toHaveURL(/\/explore\/[0-9a-f-]{36}$/);

  await page.goto("/journey");
  const july = main.getByRole("region", { name: "July 2025" });
  await expect(july.getByRole("link", { name: "Lisbon trip" })).toBeVisible();
  await expect(july.getByText("Experience lived")).toBeVisible();
  await expect(july.getByText("Lisbon, Portugal")).toBeVisible();
  await july.getByRole("link", { name: "Lisbon trip" }).click();
  await expect(page).toHaveURL(/\/explore\/[0-9a-f-]{36}$/);
});

test("the recap looks back at a year and at a month", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");

  await page.goto("/journey/recap");
  await expect(main.getByText("A quiet stretch")).toBeVisible();

  await addMoment(page, "Got married", "2023-06-10");
  await addMoment(page, "Changed jobs", "2023-09-01");
  await addMoment(page, "Another day", "2023-09-01");

  await page.goto("/journey/recap");
  const thisYear = new Date().getFullYear();
  for (let y = thisYear; y > 2023; y--) await main.getByRole("button", { name: "Previous year" }).click();
  const year = main.getByRole("region", { name: "Recap of 2023" });
  await expect(year.getByText("3", { exact: true })).toBeVisible();
  await expect(year.getByText("2", { exact: true })).toBeVisible(); // days with a moment
  await expect(year.getByRole("list", { name: "By kind" }).getByText("3 · Life moment")).toBeVisible();
  await expect(main.getByRole("region", { name: "Highlights" }).getByText("Got married")).toBeVisible();
  await expect(main.getByRole("figure", { name: "Moments per month in 2023" })).toBeVisible();

  await main.getByLabel("Month", { exact: true }).selectOption({ label: "September" });
  const sept = main.getByRole("region", { name: "Recap of September 2023" });
  await expect(sept.getByRole("list", { name: "By kind" }).getByText("2 · Life moment")).toBeVisible();
  await expect(main.getByRole("region", { name: "Highlights" }).getByText("Got married")).toHaveCount(0);

  await main.getByLabel("Month", { exact: true }).selectOption({ label: "February" });
  await expect(main.getByText("A quiet stretch")).toBeVisible();
});

test("the dashboard shows the latest moments, and nobody else can read them", async ({ page, request, browser, baseURL }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");

  await page.goto("/dashboard");
  await expect(main.getByText("Activity timeline")).toBeVisible();
  await expect(main.getByText("Meaningful moments will gather on your journey.")).toBeVisible();

  await addMoment(page, "Adopted a cat", "2025-01-15");
  await page.goto("/dashboard");
  await expect(main.getByText("Adopted a cat")).toBeVisible();
  await main.getByRole("link", { name: "Open timeline" }).click();
  await expect(page).toHaveURL(/\/journey$/);

  const ctx = await browser.newContext({ baseURL });
  for (const path of ["/api/v1/journey", "/api/v1/journey/recap"]) {
    expect((await ctx.request.get(path)).status()).toBe(401);
  }
  await ctx.close();
});

test("capture the Journey screens", async ({ page, request }, info) => {
  test.skip(!process.env.E2E_SCREENSHOTS, "set E2E_SCREENSHOTS=<dir> to capture");
  const dir = process.env.E2E_SCREENSHOTS!;
  const main = page.getByRole("main");
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");

  await addMoment(page, "Moved to Lisbon", "2024-03-01", "New city, new start");
  await addMoment(page, "Got married", "2023-06-10");
  await page.goto("/explore/new");
  await main.getByLabel("Title", { exact: true }).fill("Lisbon trip");
  await main.getByLabel("Status").selectOption({ label: "Visited" });
  await main.getByLabel("Location").fill("Lisbon, Portugal");
  await main.getByLabel("Start date").fill("2024-03-02");
  await main.getByRole("button", { name: "Save experience" }).click();
  await expect(page).toHaveURL(/\/explore\/[0-9a-f-]{36}$/);
  await addGoal(page, "Run a 5k");
  await main.getByRole("region", { name: "Progress" }).getByLabel("Status").selectOption({ label: "Achieved" });
  await expect(main.getByRole("region", { name: "Progress" }).getByLabel("Status")).toHaveValue("ACHIEVED");

  await page.goto("/journey");
  await expect(main.getByRole("link", { name: "Run a 5k" })).toBeVisible();
  await page.screenshot({ path: `${dir}/journey-timeline-${info.project.name}.png`, fullPage: true });

  await page.goto("/journey/recap");
  await main.getByRole("button", { name: "Previous year" }).click();
  await expect(main.getByRole("figure", { name: /Moments per month/ })).toBeVisible();
  await page.screenshot({ path: `${dir}/journey-recap-${info.project.name}.png`, fullPage: true });
});
