import { expect, test } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { uniqueEmail } from "./mail";
import { signUpAndLogIn } from "./session";

test.skip(!process.env.E2E_BACKEND, "needs backend + Mailpit running (set E2E_BACKEND=1)");

test("ideas are kept, moved along, pinned, filtered, edited and deleted, and found by search", async ({ page, request }) => {
  const word = `heron${randomUUID().slice(0, 6)}`;
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");

  await page.goto("/inspire");
  await expect(main.getByRole("heading", { level: 1, name: "Idea box" })).toBeVisible();
  await expect(main.getByText("The box is empty")).toBeVisible();

  await main.getByRole("button", { name: "New idea" }).click();
  await main.getByLabel("Idea", { exact: true }).fill(`Build a ${word} hide`);
  await main.getByLabel("Notes (optional)").fill("By the marsh, with a bench");
  await main.getByLabel("Where does it belong?").selectOption("CREATE");
  await main.getByRole("button", { name: "Keep this idea" }).click();
  const card = main.getByRole("listitem").filter({ hasText: `Build a ${word} hide` });
  await expect(card).toBeVisible();
  await expect(card.getByText("By the marsh, with a bench")).toBeVisible();

  await main.getByRole("button", { name: "New idea" }).click();
  await main.getByLabel("Idea", { exact: true }).fill("Learn the names of trees");
  await main.getByRole("button", { name: "Keep this idea" }).click();
  await expect(main.getByRole("listitem").filter({ hasText: "Learn the names of trees" })).toBeVisible();

  // moving it along and pinning it
  await card.getByLabel(`Status of Build a ${word} hide`).selectOption("EXPLORING");
  await card.getByRole("button", { name: `Pin Build a ${word} hide` }).click();
  await expect(card.getByText("Pinned")).toBeVisible();
  await expect(main.getByRole("list", { name: "Ideas" }).getByRole("heading").first()).toHaveText(`Build a ${word} hide`);

  // filtering
  await main.getByLabel("Status", { exact: true }).selectOption("EXPLORING");
  await expect(main.getByRole("listitem").filter({ hasText: "Learn the names of trees" })).toHaveCount(0);
  await main.getByLabel("Status", { exact: true }).selectOption("");
  await main.getByLabel("Search your ideas").fill("trees");
  await expect(card).toHaveCount(0);
  await expect(main.getByRole("listitem").filter({ hasText: "Learn the names of trees" })).toBeVisible();
  await main.getByLabel("Search your ideas").fill("zzzz");
  await expect(main.getByText("No idea matches")).toBeVisible();
  await main.getByLabel("Search your ideas").fill("");

  // editing
  await card.getByRole("button", { name: `Edit Build a ${word} hide` }).click();
  await main.getByLabel("Idea", { exact: true }).fill(`Build a ${word} hide, bigger`);
  await main.getByRole("button", { name: "Save changes" }).click();
  const renamed = main.getByRole("listitem").filter({ hasText: `${word} hide, bigger` });
  await expect(renamed).toBeVisible();

  // search finds it, and it opens the idea box
  await page.goto(`/search?q=${word}`);
  await expect(main.getByRole("status")).toContainText("1 result");
  await main.getByRole("link", { name: `Build a ${word} hide, bigger` }).click();
  await expect(page).toHaveURL(/\/inspire$/);

  // deleting asks first
  await main.getByRole("listitem").filter({ hasText: "Learn the names of trees" }).getByRole("button", { name: "Delete" }).click();
  await main.getByRole("button", { name: "Yes, delete" }).click();
  await expect(main.getByRole("heading", { name: "Learn the names of trees" })).toHaveCount(0);
});

test("a ready-made challenge is done one day at a time, and tomorrow stays closed", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");

  await page.goto("/inspire/challenges");
  await expect(main.getByText("No challenge yet")).toBeVisible();
  await main.getByRole("button", { name: "Start A week of writing" }).click();
  await expect(page).toHaveURL(/\/inspire\/challenges\/[0-9a-f-]{36}$/);
  await expect(main.getByRole("heading", { level: 1, name: "A week of writing" })).toBeVisible();
  await expect(main.getByText("0 of 7 days")).toBeVisible();

  const day1 = main.getByRole("listitem", { name: "Day 1" });
  await expect(day1.getByText("Describe the room you are in")).toBeVisible();
  await expect(main.getByRole("listitem", { name: "Day 2" }).getByText("Not yet")).toBeVisible();
  await expect(main.getByRole("button", { name: "Mark day 2 done" })).toHaveCount(0);

  await day1.getByRole("button", { name: "Add a note" }).click();
  await day1.getByLabel("Note for day 1").fill("A small, bright kitchen");
  await main.getByRole("button", { name: "Mark day 1 done" }).click();
  await expect(main.getByText("1 of 7 days")).toBeVisible();
  await expect(day1.getByText("A small, bright kitchen")).toBeVisible();

  // undo gives it back
  await day1.getByRole("button", { name: "Undo day 1" }).click();
  await expect(main.getByText("0 of 7 days")).toBeVisible();
  await main.getByRole("button", { name: "Mark day 1 done" }).click();
  await expect(main.getByText("1 of 7 days")).toBeVisible();

  // it is listed with its progress, and on the dashboard
  await page.goto("/inspire/challenges");
  await expect(main.getByRole("list", { name: "Challenges" }).getByText("1 of 7 days")).toBeVisible();
  await page.goto("/dashboard");
  await expect(page.getByRole("main").getByText("A week of writing")).toBeVisible();
});

test("your own challenge can be let go, picked up again and deleted", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  await page.goto("/inspire/challenges");

  await main.getByRole("button", { name: "Your own challenge" }).click();
  await main.getByLabel("Challenge", { exact: true }).fill("Draw every morning");
  await main.getByLabel("Number of days").fill("2");
  await main.getByRole("button", { name: "Start the challenge" }).click();
  await expect(main.getByText("Choose between 3 and 60 days")).toBeVisible();
  await main.getByLabel("Number of days").fill("5");
  await main.getByRole("button", { name: "Start the challenge" }).click();
  await expect(main.getByRole("heading", { level: 1, name: "Draw every morning" })).toBeVisible();
  await expect(main.getByText("0 of 5 days")).toBeVisible();

  await main.getByRole("button", { name: "Let this go for now" }).click();
  await expect(main.getByText("Let go for now")).toBeVisible();
  await expect(main.getByRole("button", { name: "Mark day 1 done" })).toHaveCount(0);
  await main.getByRole("button", { name: "Pick it up again" }).click();
  await expect(main.getByRole("button", { name: "Mark day 1 done" })).toBeVisible();

  await main.getByRole("button", { name: "Delete" }).click();
  await main.getByRole("button", { name: "Yes, delete" }).click();
  await expect(page).toHaveURL(/\/inspire\/challenges$/);
  await expect(main.getByText("Draw every morning")).toHaveCount(0);
});

test("ideas and challenges stay private to their owner", async ({ page, request, browser, baseURL }) => {
  const word = `okapi${randomUUID().slice(0, 6)}`;
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  await page.goto("/inspire");
  const main = page.getByRole("main");
  await main.getByRole("button", { name: "New idea" }).click();
  await main.getByLabel("Idea", { exact: true }).fill(`Find the ${word}`);
  await main.getByRole("button", { name: "Keep this idea" }).click();
  await expect(main.getByRole("heading", { name: `Find the ${word}` })).toBeVisible();

  const other = await browser.newContext({ baseURL });
  const op = await other.newPage();
  await signUpAndLogIn(op, request, uniqueEmail(), "Bob Builder");
  await op.goto("/inspire");
  await expect(op.getByRole("main").getByText("The box is empty")).toBeVisible();
  await op.goto(`/search?q=${word}`);
  await expect(op.getByRole("main").getByText("Nothing found")).toBeVisible();
  await other.close();
});

test("capture the Inspire screens", async ({ page, request }) => {
  const dir = process.env.E2E_SCREENSHOTS;
  test.skip(!dir, "set E2E_SCREENSHOTS to capture");
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  await page.goto("/inspire");
  for (const t of ["Build a heron hide", "Learn the names of trees", "A story told by a gull"]) {
    await main.getByRole("button", { name: "New idea" }).click();
    await main.getByLabel("Idea", { exact: true }).fill(t);
    await main.getByRole("button", { name: "Keep this idea" }).click();
    await expect(main.getByRole("heading", { name: t })).toBeVisible();
  }
  await page.screenshot({ path: `${dir}/inspire-ideas.png`, fullPage: true });
  await page.goto("/inspire/challenges");
  await main.getByRole("button", { name: "Start A week of making" }).click();
  await expect(main.getByRole("heading", { level: 1, name: "A week of making" })).toBeVisible();
  await main.getByRole("button", { name: "Mark day 1 done" }).click();
  await expect(main.getByText("1 of 7 days")).toBeVisible();
  await page.screenshot({ path: `${dir}/inspire-challenge.png`, fullPage: true });
  await page.goto("/inspire/challenges");
  await expect(main.getByText("1 of 7 days")).toBeVisible();
  await page.screenshot({ path: `${dir}/inspire-challenges.png`, fullPage: true });
});
