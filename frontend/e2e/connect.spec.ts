import { expect, test, type Browser, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { uniqueEmail } from "./mail";
import { signUpAndLogIn } from "./session";

test.skip(!process.env.E2E_BACKEND, "needs backend + Mailpit running (set E2E_BACKEND=1)");

/** A second person, in their own browser context. */
async function secondPerson(browser: Browser, baseURL: string) {
  const ctx = await browser.newContext({ baseURL });
  return { ctx, page: await ctx.newPage() };
}

/** Writes and publishes an article; returns its id. */
async function publishArticle(page: Page, title: string) {
  await page.goto("/write");
  await page.getByRole("button", { name: "New article" }).click();
  await expect(page).toHaveURL(/\/write\/[0-9a-f-]{36}$/);
  const id = page.url().split("/").pop()!;
  await page.getByLabel("Title", { exact: true }).fill(title);
  await page.getByLabel("Content").fill("Some thoughts about engines.");
  await expect(page.getByRole("status").filter({ hasText: "All changes saved" })).toBeVisible({ timeout: 10_000 });
  await page.getByRole("button", { name: "Publish", exact: true }).click();
  await page.getByRole("button", { name: "Publish now" }).click();
  await expect(page.getByText("Your article is live.")).toBeVisible();
  return id;
}

async function setProfilePublic(page: Page, value: boolean) {
  await page.goto("/settings");
  const box = page.getByRole("main").getByRole("checkbox", { name: /Make my profile public/ });
  await expect(box).toBeVisible();
  if ((await box.isChecked()) !== value) await box.click();
  if (value) await expect(box).toBeChecked();
  else await expect(box).not.toBeChecked();
}

test("a public profile is found, followed and read; likes, comments and saves reach the author", async ({ page, request, browser, baseURL }) => {
  const tag = randomUUID().slice(0, 6);
  const adaName = `Ada ${tag}`;
  const bobName = `Bob ${tag}`;
  const main = page.getByRole("main");

  await signUpAndLogIn(page, request, uniqueEmail(), adaName);
  const articleId = await publishArticle(page, "Notes on engines");

  // a profile is private until its owner says otherwise: even its address answers 404
  const me = (await (await page.request.get("/api/v1/users/me")).json()) as { id: string };
  const profilePath = `/u/${me.id}`;
  const stranger = await secondPerson(browser, baseURL!);
  expect((await stranger.page.goto(profilePath))!.status()).toBe(404);
  await setProfilePublic(page, true);
  await expect(main.getByRole("link", { name: "View my public profile" })).toHaveAttribute("href", profilePath);

  // anyone can read it, with what its owner published, and no e-mail address
  const res = await stranger.page.goto(profilePath);
  expect(res!.status()).toBe(200);
  await expect(stranger.page.getByRole("heading", { level: 1, name: adaName })).toBeVisible();
  // the page header must not nest one link inside another (invalid HTML, a hydration error in the browser)
  await expect(stranger.page.locator("a a")).toHaveCount(0);
  await expect(stranger.page.getByRole("link", { name: "Notes on engines" })).toBeVisible();
  await expect(stranger.page.getByRole("link", { name: "Log in to follow" })).toBeVisible();
  expect(await stranger.page.content()).not.toContain("@example.com");

  // a second person finds her, follows her and sees the article in their feed
  const bob = await secondPerson(browser, baseURL!);
  await signUpAndLogIn(bob.page, request, uniqueEmail(), bobName);
  const bobMain = bob.page.getByRole("main");
  await bob.page.goto("/connect");
  await expect(bobMain.getByText("Your feed is quiet")).toBeVisible();
  await bobMain.getByRole("link", { name: "Find people" }).click();
  await bobMain.getByLabel("Search by name").fill(adaName);
  await expect(bobMain.getByRole("link", { name: adaName })).toBeVisible();
  await bobMain.getByRole("button", { name: `Follow ${adaName}` }).click();
  await expect(bobMain.getByRole("button", { name: `Unfollow ${adaName}` })).toBeVisible();

  await bob.page.goto("/connect");
  const card = bobMain.getByRole("listitem").filter({ hasText: "Notes on engines" });
  await expect(card).toBeVisible();
  await card.getByRole("button", { name: "Like (0)" }).click();
  await expect(card.getByRole("button", { name: "Like (1)" })).toHaveAttribute("aria-pressed", "true");
  await card.getByRole("button", { name: "Save" }).click();
  await expect(card.getByRole("button", { name: "Save" })).toHaveAttribute("aria-pressed", "true");

  // comment on the public article page
  await card.getByRole("link", { name: "Notes on engines" }).click();
  await expect(bob.page).toHaveURL(new RegExp(`/p/${articleId}$`));
  const comments = bob.page.getByRole("region", { name: /Comments/ });
  await comments.getByLabel("Add a comment").fill("Lovely piece. <b>not bold</b>");
  await comments.getByRole("button", { name: "Post comment" }).click();
  await expect(comments.getByText("Lovely piece. <b>not bold</b>")).toBeVisible(); // text, never markup
  await expect(comments.getByRole("heading", { name: "Comments (1)" })).toBeVisible();

  // reporting is a small form and a thank-you
  await bob.page.getByRole("button", { name: /^Report/ }).first().click();
  await bob.page.getByRole("form", { name: "Report this article" }).getByRole("button", { name: "Send report" }).click();
  await expect(bob.page.getByText("Thank you. An administrator will take a look.")).toBeVisible();

  // the author hears about all three
  await page.goto("/connect/notifications");
  await expect(main.getByText("started following you")).toBeVisible();
  await expect(main.getByText("liked “Notes on engines”")).toBeVisible();
  await expect(main.getByText("commented on “Notes on engines”")).toBeVisible();
  await expect(page.getByRole("navigation", { name: "Connect sections" }).getByText("3 unread")).toBeVisible();
  await main.getByRole("button", { name: "Mark all as read" }).click();
  await expect(page.getByRole("navigation", { name: "Connect sections" }).getByText(/unread/)).toHaveCount(0);
  await main.getByLabel("Unread only").check();
  await expect(main.getByText("Nothing unread")).toBeVisible();

  // she can remove a comment on her own article
  await page.goto(`/p/${articleId}`);
  const hers = page.getByRole("region", { name: /Comments/ });
  await expect(page.locator("a a")).toHaveCount(0);
  await hers.getByRole("button", { name: "Delete" }).click();
  await hers.getByRole("button", { name: "Yes, delete this comment" }).click();
  await expect(hers.getByText("No comments yet")).toBeVisible();

  // saved items are private to the one who saved them
  await bob.page.goto("/connect/saved");
  await expect(bobMain.getByRole("link", { name: "Notes on engines" })).toBeVisible();
  await page.goto("/connect/saved");
  await expect(main.getByText("Nothing saved yet")).toBeVisible();

  // a signed-out reader sees the counts and an invitation, not the actions
  await stranger.page.goto(`/p/${articleId}`);
  await expect(stranger.page.getByRole("link", { name: "Log in to like, save or comment" })).toBeVisible();
  await expect(stranger.page.getByRole("button", { name: /^Like/ })).toHaveCount(0);

  // going private again takes her out of the feed, the directory and the public web at once
  await setProfilePublic(page, false);
  expect((await stranger.page.goto(profilePath))!.status()).toBe(404);
  await bob.page.goto("/connect");
  await expect(bobMain.getByText("Your feed is quiet")).toBeVisible();
  await bob.page.goto("/connect/people");
  await bobMain.getByLabel("Search by name").fill(adaName);
  await expect(bobMain.getByText("Nobody by that name")).toBeVisible();

  await stranger.ctx.close();
  await bob.ctx.close();
});

test("the dashboard shows what the people you follow shared", async ({ page, request, browser, baseURL }) => {
  const tag = randomUUID().slice(0, 6);
  const adaName = `Ada ${tag}`;
  await signUpAndLogIn(page, request, uniqueEmail(), adaName);
  await publishArticle(page, "Engines, again");
  await setProfilePublic(page, true);

  const bob = await secondPerson(browser, baseURL!);
  await signUpAndLogIn(bob.page, request, uniqueEmail(), `Bob ${tag}`);
  const bobMain = bob.page.getByRole("main");
  await expect(bobMain.getByText("Nothing from others yet")).toBeVisible();

  await bob.page.goto("/connect/people");
  await bobMain.getByLabel("Search by name").fill(adaName);
  await bobMain.getByRole("button", { name: `Follow ${adaName}` }).click();
  await expect(bobMain.getByRole("button", { name: `Unfollow ${adaName}` })).toBeVisible();

  await bob.page.goto("/dashboard");
  await expect(bobMain.getByRole("link", { name: "Engines, again" })).toBeVisible();
  await bobMain.getByRole("link", { name: "Open your feed" }).click();
  await expect(bob.page).toHaveURL(/\/connect$/);

  await bob.ctx.close();
});

test("the private endpoints refuse a stranger", async ({ browser, baseURL }) => {
  const ctx = await browser.newContext({ baseURL });
  for (const path of ["/api/v1/feed", "/api/v1/bookmarks", "/api/v1/notifications", "/api/v1/profiles", "/api/v1/admin/reports"]) {
    expect((await ctx.request.get(path)).status(), path).toBe(401);
  }
  await ctx.close();
});

test("capture the Connect screens", async ({ page, request, browser, baseURL }, info) => {
  test.skip(!process.env.E2E_SCREENSHOTS, "set E2E_SCREENSHOTS=<dir> to capture");
  const dir = process.env.E2E_SCREENSHOTS!;
  const tag = randomUUID().slice(0, 6);
  const adaName = `Ada ${tag}`;
  await signUpAndLogIn(page, request, uniqueEmail(), adaName);
  const id = await publishArticle(page, "Notes on engines");
  await setProfilePublic(page, true);
  const profilePath = (await page.getByRole("main").getByRole("link", { name: "View my public profile" }).getAttribute("href"))!;

  const bob = await secondPerson(browser, baseURL!);
  await signUpAndLogIn(bob.page, request, uniqueEmail(), `Bob ${tag}`);
  await bob.page.goto("/connect/people");
  await bob.page.getByRole("main").getByLabel("Search by name").fill(adaName);
  await bob.page.getByRole("main").getByRole("button", { name: `Follow ${adaName}` }).click();
  await expect(bob.page.getByRole("main").getByRole("button", { name: `Unfollow ${adaName}` })).toBeVisible();
  await bob.page.screenshot({ path: `${dir}/connect-people-${info.project.name}.png`, fullPage: true });

  await bob.page.goto(`/p/${id}`);
  await bob.page.getByRole("button", { name: "Like (0)" }).click();
  await bob.page.getByLabel("Add a comment").fill("Lovely piece.");
  await bob.page.getByRole("button", { name: "Post comment" }).click();
  await expect(bob.page.getByText("Lovely piece.")).toBeVisible();
  await bob.page.screenshot({ path: `${dir}/connect-article-${info.project.name}.png`, fullPage: true });

  await bob.page.goto("/connect");
  await expect(bob.page.getByRole("main").getByText("Notes on engines")).toBeVisible();
  await bob.page.screenshot({ path: `${dir}/connect-feed-${info.project.name}.png`, fullPage: true });
  await bob.page.goto(profilePath);
  await expect(bob.page.getByRole("heading", { level: 1, name: adaName })).toBeVisible();
  await bob.page.screenshot({ path: `${dir}/connect-profile-${info.project.name}.png`, fullPage: true });

  await page.goto("/connect/notifications");
  await expect(page.getByRole("main").getByText("started following you")).toBeVisible();
  await page.screenshot({ path: `${dir}/connect-notifications-${info.project.name}.png`, fullPage: true });
  await page.goto("/settings");
  await page.screenshot({ path: `${dir}/connect-settings-${info.project.name}.png`, fullPage: true });
  await bob.ctx.close();
});
