import AxeBuilder from "@axe-core/playwright";
import { expect, test, type Page } from "@playwright/test";
import { uniqueEmail } from "./mail";
import { signUpAndLogIn } from "./session";

test.skip(!process.env.E2E_BACKEND, "needs backend + Mailpit running (set E2E_BACKEND=1)");

const TAGS = ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa", "wcag22aa", "best-practice"];

/** Runs axe on the current page and returns a readable list of every violation, whatever its impact. */
async function violations(page: Page, label: string): Promise<string[]> {
  const result = await new AxeBuilder({ page }).withTags(TAGS).analyze();
  return result.violations.map((v) => `${label} [${v.impact}] ${v.id}: ${v.help} (${v.nodes.length}) e.g. ${v.nodes[0]?.target.join(" ")}`);
}

const PUBLIC_ROUTES = ["/", "/login", "/register", "/forgot-password"];

const APP_ROUTES = [
  "/dashboard",
  "/write",
  "/write/new",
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
  "/connect/saved",
  "/connect/notifications",
  "/journey",
  "/search?q=test",
  "/stats",
  "/settings",
];

test("public pages have no accessibility violations", async ({ page }) => {
  const found: string[] = [];
  for (const route of PUBLIC_ROUTES) {
    await page.goto(route);
    await page.waitForLoadState("domcontentloaded");
    found.push(...(await violations(page, route)));
  }
  expect(found).toEqual([]);
});

test("every page of the app has no accessibility violations", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const found: string[] = [];
  for (const route of APP_ROUTES) {
    await page.goto(route);
    await expect(page.getByRole("main")).toBeVisible();
    await page.waitForTimeout(400); // let queries settle so loaded states are checked, not only skeletons
    found.push(...(await violations(page, route)));
  }
  expect(found).toEqual([]);
});

test("pages with real content have no accessibility violations", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  const found: string[] = [];

  // an idea, pinned, and its edit form
  await page.goto("/inspire");
  await main.getByRole("button", { name: "New idea" }).click();
  await main.getByLabel("Idea", { exact: true }).fill("A lighthouse story");
  await main.getByLabel("Notes (optional)").fill("Told by the gull");
  await main.getByRole("button", { name: "Keep this idea" }).click();
  await expect(main.getByRole("heading", { name: "A lighthouse story" })).toBeVisible();
  found.push(...(await violations(page, "/inspire with an idea")));
  await main.getByRole("button", { name: "Edit A lighthouse story" }).click();
  found.push(...(await violations(page, "/inspire editing an idea")));

  // a challenge
  await page.goto("/inspire/challenges");
  await main.getByRole("button", { name: "Start A week of writing" }).click();
  await expect(main.getByRole("heading", { level: 1, name: "A week of writing" })).toBeVisible();
  await main.getByRole("button", { name: "Mark day 1 done" }).click();
  await expect(main.getByText("1 of 7 days")).toBeVisible();
  found.push(...(await violations(page, "a challenge")));
  await page.goto("/inspire/challenges");
  await expect(main.getByText("1 of 7 days")).toBeVisible();
  found.push(...(await violations(page, "/inspire/challenges with a challenge")));

  // a goal and its page
  await page.goto("/grow/goals");
  await main.getByRole("button", { name: "New goal" }).click();
  await main.getByLabel("Goal", { exact: true }).fill("Run a 10k");
  await main.getByRole("button", { name: "Add goal" }).click();
  await expect(page).toHaveURL(/\/grow\/goals\/[0-9a-f-]{36}$/);
  found.push(...(await violations(page, "a goal")));

  // the editor with an article
  await page.goto("/write/new");
  await expect(main).toBeVisible();
  await page.waitForTimeout(600);
  found.push(...(await violations(page, "the editor")));

  expect(found).toEqual([]);
});

test("the keyboard gets past the navigation straight to the content, and focus is always visible", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  await page.goto("/inspire");
  await expect(page.getByRole("main")).toBeVisible();

  await page.keyboard.press("Tab");
  const skip = page.getByRole("link", { name: "Skip to content" });
  await expect(skip).toBeFocused();
  await expect(skip).toBeVisible();
  await page.keyboard.press("Enter");
  await expect(page).toHaveURL(/#main$/);

  // from the content, every control reached by Tab shows where the focus is
  const unseen: string[] = [];
  for (let i = 0; i < 12; i++) {
    await page.keyboard.press("Tab");
    const info = await page.evaluate(() => {
      const el = document.activeElement as HTMLElement | null;
      if (!el || el === document.body) return null;
      const cs = getComputedStyle(el);
      const outline = cs.outlineStyle !== "none" && parseFloat(cs.outlineWidth) > 0;
      const ring = cs.boxShadow !== "none";
      const border = el.matches("input, textarea, select"); // these change their border colour on focus
      return { label: el.getAttribute("aria-label") ?? el.textContent?.trim().slice(0, 30) ?? el.tagName, visible: outline || ring || border };
    });
    if (info && !info.visible) unseen.push(info.label);
  }
  expect(unseen).toEqual([]);
});
