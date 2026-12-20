import { expect, test, type Browser } from "@playwright/test";
import { uniqueEmail } from "./mail";
import { signUpAndLogIn } from "./session";

test.skip(!process.env.E2E_BACKEND, "needs backend + Mailpit running (set E2E_BACKEND=1)");

test("a goal with steps moves forward as steps are ticked and can be marked achieved", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");

  await page.goto("/grow/goals");
  await expect(main.getByRole("heading", { level: 1, name: "Goals" })).toBeVisible();
  await main.getByRole("button", { name: "New goal" }).click();
  await main.getByLabel("Goal", { exact: true }).fill("Run a 5k");
  await main.getByLabel("Category").fill("Health");
  await main.getByRole("button", { name: "Add goal" }).click();

  // saving a new goal opens it
  await expect(page).toHaveURL(/\/grow\/goals\/[0-9a-f-]{36}$/);
  await expect(main.getByRole("heading", { level: 1, name: "Run a 5k" })).toBeVisible();

  const steps = main.getByRole("region", { name: "Steps" });
  for (const s of ["Buy shoes", "Run 2 km", "Run 5 km"]) {
    await steps.getByLabel("New step").fill(s);
    await steps.getByRole("button", { name: "Add step" }).click();
    await expect(steps.getByText(s, { exact: true })).toBeVisible();
  }
  const progress = main.getByRole("region", { name: "Progress" });
  await expect(progress.getByText("0% · 0 of 3 steps")).toBeVisible();

  await steps.getByRole("checkbox", { name: "Buy shoes" }).click();
  await expect(steps.getByRole("checkbox", { name: "Buy shoes" })).toBeChecked();
  await expect(progress.getByText("33% · 1 of 3 steps")).toBeVisible();

  await steps.getByRole("checkbox", { name: "Run 2 km" }).click();
  await expect(steps.getByRole("checkbox", { name: "Run 2 km" })).toBeChecked();
  await steps.getByRole("checkbox", { name: "Run 5 km" }).click();
  await expect(steps.getByRole("checkbox", { name: "Run 5 km" })).toBeChecked();
  await expect(progress.getByText("100% · 3 of 3 steps")).toBeVisible();

  await progress.getByRole("button", { name: "Mark as achieved" }).click();
  await expect(progress.getByLabel("Status")).toHaveValue("ACHIEVED");

  // gentle wording: a goal can be let go
  await progress.getByLabel("Status").selectOption({ label: "Let go" });
  await expect(progress.getByLabel("Status")).toHaveValue("LET_GO");

  await steps.getByRole("button", { name: "Delete step: Run 5 km" }).click();
  await expect(steps.getByText("Run 5 km", { exact: true })).toHaveCount(0);

  await main.getByRole("button", { name: "Delete goal" }).click();
  await main.getByRole("button", { name: "Yes, delete this goal" }).click();
  await expect(page).toHaveURL(/\/grow\/goals$/);
  await expect(main.getByRole("link", { name: "Run a 5k" })).toHaveCount(0);
});

test("habits are ticked from today's list and from the 14-day strip, and an empty day is just empty", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");

  await page.goto("/grow/habits");
  await main.getByLabel("Habit", { exact: true }).fill("Stretch");
  await main.getByRole("button", { name: "Add habit" }).click();
  await expect(main.getByRole("list", { name: "Habits" }).getByText("Stretch")).toBeVisible();

  const today = main.getByRole("list", { name: /Last 14 days of Stretch/ }).getByRole("button").last();
  await expect(today).toHaveAttribute("aria-pressed", "false");
  await today.click();
  await expect(today).toHaveAttribute("aria-pressed", "true");

  // the Today page sees the same habit as done
  await page.goto("/grow");
  const habitsToday = main.getByRole("list", { name: "Habits for today" });
  await expect(habitsToday.getByLabel(/Stretch/)).toBeChecked();
  await expect(main.getByText("1 of 1", { exact: true })).toBeVisible();

  await habitsToday.getByLabel(/Stretch/).click();
  await expect(habitsToday.getByLabel(/Stretch/)).not.toBeChecked();

  // archived habits leave the daily list but are not lost
  await page.goto("/grow/habits");
  await main.getByRole("button", { name: "Archive", exact: true }).click();
  await expect(main.getByRole("button", { name: "Archive", exact: true })).toHaveCount(0);
  await page.goto("/grow");
  await expect(main.getByText("No habits yet")).toBeVisible();
});

test("weekly objectives can be added, ticked and removed", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");

  await page.goto("/grow");
  await main.getByLabel("New objective").fill("Call grandma");
  await main.getByRole("button", { name: "Add", exact: true }).click();
  const list = main.getByRole("list", { name: "Objectives of the week" });
  await expect(list.getByText("Call grandma")).toBeVisible();

  await list.getByRole("checkbox", { name: "Call grandma" }).click();
  await expect(list.getByRole("checkbox", { name: "Call grandma" })).toBeChecked();
  await expect(main.getByText("1 of 1 done")).toBeVisible();

  await list.getByRole("button", { name: "Delete objective: Call grandma" }).click();
  await expect(main.getByText(/Nothing planned for this week yet/)).toBeVisible();
});

test("journal entries of every kind can be written, filtered, searched, edited and deleted", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");

  await page.goto("/grow/journal");
  await expect(main.getByText("Your journal is empty")).toBeVisible();

  async function write(kind: string, content: string, extra?: (m: typeof main) => Promise<void>) {
    await main.getByRole("button", { name: "New entry" }).click();
    const form = main.getByRole("region", { name: "New entry" });
    await form.getByLabel("Kind").selectOption({ label: kind });
    await form.getByLabel("Entry").fill(content);
    if (extra) await extra(form);
    await form.getByRole("button", { name: "Save entry" }).click();
    await expect(main.getByRole("list", { name: "Entries" }).getByText(content)).toBeVisible();
  }

  await write("Reflection", "Slow morning, good coffee");
  await write("Gratitude", "My sister called");
  await write("Activity", "Worked through the SQL course", async (form) => {
    await form.getByLabel(/Time spent/).fill("90");
  });
  await expect(main.getByText("1 h 30 min")).toBeVisible();

  await main.getByRole("tab", { name: "Gratitude" }).click();
  const entries = main.getByRole("list", { name: "Entries" });
  await expect(entries.getByRole("listitem")).toHaveCount(1);
  await expect(entries.getByText("My sister called")).toBeVisible();

  await main.getByRole("tab", { name: "All" }).click();
  await main.getByLabel("Search").fill("SQL");
  await expect(entries.getByRole("listitem")).toHaveCount(1);
  await main.getByLabel("Search").fill("");

  await entries.getByRole("listitem").filter({ hasText: "Slow morning" }).getByRole("button", { name: "Edit" }).click();
  await main.getByRole("textbox", { name: "Entry" }).fill("Slow morning, great coffee");
  await main.getByRole("button", { name: "Save changes" }).click();
  await expect(entries.getByText("Slow morning, great coffee")).toBeVisible();

  const gone = entries.getByRole("listitem").filter({ hasText: "My sister called" });
  await gone.getByRole("button", { name: "Delete" }).click();
  await gone.getByRole("button", { name: "Yes, delete this entry" }).click();
  await expect(entries.getByText("My sister called")).toHaveCount(0);

  // the Today page can open the composer with a kind already chosen
  await page.goto("/grow/journal?new=GRATITUDE");
  await expect(main.getByRole("region", { name: "New entry" }).getByLabel("Kind")).toHaveValue("GRATITUDE");
});

test("a mood check-in can be saved, updated and removed, and stays private", async ({ page, request, browser, baseURL }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");

  await page.goto("/grow/mood");
  await expect(main.getByRole("heading", { level: 1, name: "Mood" })).toBeVisible();
  await expect(main.getByText("No check-ins yet")).toBeVisible();

  const form = main.getByRole("region", { name: "Check-in" });
  await form.getByRole("radiogroup", { name: "Mood" }).getByRole("radio", { name: /Good/ }).click();
  await form.getByRole("radiogroup", { name: "Energy" }).getByRole("radio", { name: /Steady/ }).click();
  await form.getByLabel("A note (optional)").fill("Long walk after lunch");
  await form.getByRole("button", { name: "Save check-in" }).click();

  const history = main.getByRole("list", { name: "Check-ins", exact: true });
  await expect(history.getByText("Today · Good")).toBeVisible();
  await expect(history.getByText("Long walk after lunch")).toBeVisible();
  await expect(main.getByText(/1 check-in in the last 30 days/)).toBeVisible();

  await form.getByRole("radiogroup", { name: "Mood" }).getByRole("radio", { name: /Great/ }).click();
  await form.getByRole("button", { name: "Update check-in" }).click();
  await expect(history.getByText("Today · Great")).toBeVisible();

  await form.getByRole("button", { name: "Remove" }).click();
  await form.getByRole("button", { name: "Yes, remove this check-in" }).click();
  await expect(main.getByText("No check-ins yet")).toBeVisible();

  // someone who is not logged in cannot read any of it
  const ctx = await (browser as Browser).newContext({ baseURL });
  for (const path of ["/api/v1/mood", "/api/v1/journal", "/api/v1/goals", "/api/v1/habits", "/api/v1/grow/overview"]) {
    expect((await ctx.request.get(path)).status()).toBe(401);
  }
  await ctx.close();
});

test("the dashboard shows goals in focus", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");

  await page.goto("/grow/goals");
  await main.getByRole("button", { name: "New goal" }).click();
  await main.getByLabel("Goal", { exact: true }).fill("Learn to sail");
  await main.getByRole("button", { name: "Add goal" }).click();
  await expect(page).toHaveURL(/\/grow\/goals\/[0-9a-f-]{36}$/);

  await page.goto("/dashboard");
  await expect(main.getByText("Personal goals")).toBeVisible();
  await expect(main.getByRole("link", { name: /Learn to sail/ })).toBeVisible();
});

test("capture the Grow screens", async ({ page, request }, info) => {
  test.skip(!process.env.E2E_SCREENSHOTS, "set E2E_SCREENSHOTS=<dir> to capture");
  const dir = process.env.E2E_SCREENSHOTS!;
  const main = page.getByRole("main");
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");

  await page.goto("/grow/goals");
  await main.getByRole("button", { name: "New goal" }).click();
  await main.getByLabel("Goal", { exact: true }).fill("Run a 5k");
  await main.getByLabel("Category").fill("Health");
  await main.getByRole("button", { name: "Add goal" }).click();
  const steps = main.getByRole("region", { name: "Steps" });
  for (const s of ["Buy shoes", "Run 2 km", "Run 5 km"]) {
    await steps.getByLabel("New step").fill(s);
    await steps.getByRole("button", { name: "Add step" }).click();
    await expect(steps.getByText(s, { exact: true })).toBeVisible();
  }
  await steps.getByRole("checkbox", { name: "Buy shoes" }).click();
  await expect(main.getByText("33% · 1 of 3 steps")).toBeVisible();
  await page.screenshot({ path: `${dir}/grow-goal-${info.project.name}.png`, fullPage: true });

  await page.goto("/grow/habits");
  await main.getByLabel("Habit", { exact: true }).fill("Stretch");
  await main.getByRole("button", { name: "Add habit" }).click();
  await main.getByRole("list", { name: /Last 14 days of Stretch/ }).getByRole("button").last().click();

  await page.goto("/grow");
  await main.getByLabel("New objective").fill("Call grandma");
  await main.getByRole("button", { name: "Add", exact: true }).click();
  await expect(main.getByText("Call grandma")).toBeVisible();
  await page.screenshot({ path: `${dir}/grow-today-${info.project.name}.png`, fullPage: true });

  await page.goto("/grow/mood");
  const form = main.getByRole("region", { name: "Check-in" });
  await form.getByRole("radiogroup", { name: "Mood" }).getByRole("radio", { name: /Good/ }).click();
  await form.getByLabel("A note (optional)").fill("Long walk after lunch");
  await form.getByRole("button", { name: "Save check-in" }).click();
  await expect(main.getByText("Today · Good")).toBeVisible();
  await page.screenshot({ path: `${dir}/grow-mood-${info.project.name}.png`, fullPage: true });
});
