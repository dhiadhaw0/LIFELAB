import { expect, test, type Browser, type Page } from "@playwright/test";
import { uniqueEmail } from "./mail";
import { PNG, signUpAndLogIn } from "./session";

test.skip(!process.env.E2E_BACKEND, "needs backend + Mailpit running (set E2E_BACKEND=1)");

/** Opens a context with no cookies, like a stranger who was sent a link. */
async function stranger(browser: Browser, baseURL: string) {
  const ctx = await browser.newContext({ baseURL });
  return { ctx, page: await ctx.newPage() };
}

async function startArticle(page: Page) {
  await page.goto("/write");
  await page.getByRole("button", { name: "New article" }).click();
  await expect(page).toHaveURL(/\/write\/[0-9a-f-]{36}$/);
  return page.url().split("/").pop()!;
}

async function waitSaved(page: Page) {
  await expect(page.getByRole("status").filter({ hasText: "All changes saved" })).toBeVisible({ timeout: 10_000 });
}

test("write an article: autosave, formatting, preview, and it survives a reload", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  await startArticle(page);

  await page.getByLabel("Title", { exact: true }).fill("Notes on the analytical engine");
  await page.getByLabel("Subtitle").fill("A first sketch");
  await page.getByLabel("Content").fill("hello world");
  await expect(page.getByRole("status")).toContainText("Unsaved changes");
  await waitSaved(page);

  // toolbar: select "world" and make it bold
  await page.getByLabel("Content").evaluate((el: HTMLTextAreaElement) => el.setSelectionRange(6, 11));
  await page.getByRole("button", { name: /Bold/ }).click();
  await expect(page.getByLabel("Content")).toHaveValue("hello **world**");
  await expect(page.getByRole("status")).toContainText("Unsaved changes");
  await waitSaved(page);

  await page.getByRole("button", { name: "Preview" }).click();
  await expect(page.getByRole("article", { name: "Preview" }).locator("strong")).toHaveText("world");
  await expect(page.getByRole("heading", { level: 1, name: "Notes on the analytical engine" })).toBeVisible();

  await page.reload();
  await expect(page.getByLabel("Title", { exact: true })).toHaveValue("Notes on the analytical engine");
  await expect(page.getByLabel("Content")).toHaveValue("hello **world**");
});

test("publish: public page for strangers, scripts stay inert, unpublish takes it offline", async ({ page, request, browser, baseURL }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Grace Hopper");
  const id = await startArticle(page);

  await page.getByLabel("Title", { exact: true }).fill("Compilers for everyone");
  await page.getByLabel("Content").fill("# Why\n\nBecause **people** matter.\n\n<script>window.__pwned = true</script>\n\n![x](https://evil.example/p.gif)");
  await page.getByRole("button", { name: "Details" }).click();
  await page.getByLabel("Category").selectOption("technology");
  await page.getByLabel("Tags").fill("compilers");
  await page.getByLabel("Tags").press("Enter");
  await expect(page.getByRole("list", { name: "Current tags" })).toContainText("compilers");

  // not public yet
  const first = await stranger(browser, baseURL!);
  expect((await first.page.goto(`/p/${id}`))!.status()).toBe(404);

  await page.getByRole("button", { name: "Publish", exact: true }).click();
  await expect(page.getByRole("group", { name: "Confirm publishing" })).toContainText("Anyone with the link");
  await page.getByRole("button", { name: "Publish now" }).click();
  await expect(page.getByText("Your article is live.")).toBeVisible();

  const reader = await stranger(browser, baseURL!);
  const res = await reader.page.goto(`/p/${id}`);
  expect(res!.status()).toBe(200);
  await expect(reader.page.getByRole("heading", { level: 1, name: "Compilers for everyone" })).toBeVisible();
  await expect(reader.page.getByText("Grace Hopper")).toBeVisible();
  await expect(reader.page.getByRole("heading", { level: 2, name: "Why" })).toBeVisible();
  await expect(reader.page.getByText("#compilers")).toBeVisible();
  await expect(reader.page.getByText("Technology")).toBeVisible();
  expect(await reader.page.evaluate(() => (window as unknown as { __pwned?: boolean }).__pwned)).toBeUndefined();
  expect(await reader.page.locator("article script, article img[src*='evil']").count()).toBe(0);

  // the public API answers for the reader, but not with the author's private tooling
  expect((await reader.page.request.get(`/api/v1/posts/${id}`)).status()).toBe(200);
  expect((await reader.page.request.get(`/api/v1/posts`)).status()).toBe(401);

  await page.getByRole("button", { name: "Unpublish" }).click();
  await expect(page.getByText(/no longer public/)).toBeVisible();
  expect((await reader.page.goto(`/p/${id}`))!.status()).toBe(404);
  await first.ctx.close();
  await reader.ctx.close();
});

test("a journal entry is private by nature and cannot be published or read by others", async ({ page, request, browser, baseURL }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Anne Frank");
  await page.goto("/write");
  await page.getByRole("button", { name: "New journal entry" }).click();
  await expect(page).toHaveURL(/\/write\/[0-9a-f-]{36}$/);
  const id = page.url().split("/").pop()!;

  await page.getByLabel("Content").fill("Dear diary, today I wrote tests.");
  await waitSaved(page);
  await expect(page.getByRole("button", { name: "Publish", exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Details" }).click();
  await expect(page.getByText(/always private/)).toBeVisible();

  const reader = await stranger(browser, baseURL!);
  expect((await reader.page.goto(`/p/${id}`))!.status()).toBe(404);
  expect((await reader.page.request.get(`/api/v1/posts/${id}`)).status()).toBe(404);
  await reader.ctx.close();
});

test("other people cannot open or edit your posts", async ({ page, request, browser, baseURL }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Owner One");
  await startArticle(page);
  await page.getByLabel("Title", { exact: true }).fill("Mine alone");
  await waitSaved(page);
  const url = page.url();

  const other = await browser.newContext({ baseURL: baseURL! });
  const otherPage = await other.newPage();
  await signUpAndLogIn(otherPage, request, uniqueEmail(), "Intruder");
  await otherPage.goto(url);
  await expect(otherPage.getByRole("heading", { name: "We cannot find that post" })).toBeVisible();
  await otherPage.goto("/write");
  await expect(otherPage.getByText("Mine alone")).toHaveCount(0);
  await other.close();
});

test("cover image: private while a draft, public with the published article, gone when removed", async ({ page, request, browser, baseURL }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Katherine Johnson");
  const id = await startArticle(page);
  await page.getByLabel("Title", { exact: true }).fill("With a cover");
  await page.getByLabel("Content").fill("Some words.");
  await page.getByRole("button", { name: "Details" }).click();

  await page.getByLabel("Cover image file").setInputFiles({ name: "notes.txt", mimeType: "text/plain", buffer: Buffer.from("no") });
  await expect(page.getByRole("main").getByRole("alert")).toContainText("JPEG or PNG");

  await page.getByLabel("Cover image file").setInputFiles({ name: "cover.png", mimeType: "image/png", buffer: PNG });
  const cover = page.getByRole("img", { name: "Current cover" });
  await expect(cover).toBeVisible();
  const src = (await cover.getAttribute("src"))!;
  expect(src).toMatch(/^\/api\/v1\/files\//);
  await waitSaved(page);

  const reader = await stranger(browser, baseURL!);
  expect((await reader.page.request.get(src)).status()).toBe(404); // private draft
  await page.getByRole("button", { name: "Publish", exact: true }).click();
  await page.getByRole("button", { name: "Publish now" }).click();
  await expect(page.getByText("Your article is live.")).toBeVisible();
  expect((await reader.page.request.get(src)).status()).toBe(200);
  await reader.page.goto(`/p/${id}`);
  await expect(reader.page.locator("article img").first()).toBeVisible();

  await page.getByRole("button", { name: "Remove" }).click();
  await expect(page.getByRole("img", { name: "Current cover" })).toHaveCount(0);
  await expect.poll(async () => (await reader.page.request.get(src)).status(), { timeout: 10_000 }).toBe(404); // file deleted with the cover
  await reader.ctx.close();
});

test("the writing list searches, filters, groups by month, and deletes after confirmation", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Margaret Hamilton");

  for (const [title, body] of [["Alpha apples", "red fruit"], ["Beta bananas", "yellow fruit"]]) {
    await startArticle(page);
    await page.getByLabel("Title", { exact: true }).fill(title);
    await page.getByLabel("Content").fill(body);
    await waitSaved(page);
  }

  await page.goto("/write");
  const list = page.getByRole("main");
  await expect(list.getByRole("link", { name: "Alpha apples" })).toBeVisible();
  await expect(list.getByRole("link", { name: "Beta bananas" })).toBeVisible();
  await expect(list.getByRole("region", { name: /\d{4}$/ })).toHaveCount(1); // one month group
  await expect(page.getByRole("region", { name: "Writing statistics" })).toContainText("Drafts");

  await page.getByLabel("Search").fill("yellow");
  await expect(list.getByRole("link", { name: "Alpha apples" })).toHaveCount(0);
  await expect(list.getByRole("link", { name: "Beta bananas" })).toBeVisible();

  await page.getByLabel("Search").fill("zzz-nothing");
  await expect(page.getByText("Nothing matches those filters")).toBeVisible();
  await page.getByLabel("Search").fill("");

  await page.getByLabel("Status").selectOption("PUBLISHED");
  await expect(page.getByText("Nothing matches those filters")).toBeVisible();
  await page.getByLabel("Status").selectOption("");

  // dashboard shows what was just written
  await page.goto("/dashboard");
  await expect(page.getByRole("link", { name: "Beta bananas" })).toBeVisible();

  await page.goto("/write");
  await page.getByRole("listitem").filter({ hasText: "Alpha apples" }).getByRole("button", { name: "Delete" }).click();
  await expect(page.getByRole("link", { name: "Alpha apples" })).toBeVisible(); // not yet: it asked first
  await page.getByRole("button", { name: "Yes, delete" }).click();
  await expect(page.getByRole("link", { name: "Alpha apples" })).toHaveCount(0);
  await expect(page.getByRole("link", { name: "Beta bananas" })).toBeVisible();
});

test("two tabs: the second tab is told about the conflict instead of overwriting", async ({ page, request, context }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Hedy Lamarr");
  await startArticle(page);
  await page.getByLabel("Title", { exact: true }).fill("Version one");
  await waitSaved(page);

  const second = await context.newPage();
  await second.goto(page.url());
  await expect(second.getByLabel("Title", { exact: true })).toHaveValue("Version one");

  await second.getByLabel("Title", { exact: true }).fill("Edited in tab two");
  await waitSaved(second);

  await page.getByLabel("Title", { exact: true }).fill("Edited in tab one");
  await expect(page.getByRole("status")).toContainText("Changed in another tab", { timeout: 10_000 });

  await page.getByRole("button", { name: "Reload" }).click();
  await expect(page.getByLabel("Title", { exact: true })).toHaveValue("Edited in tab two"); // nothing was lost or overwritten
});
