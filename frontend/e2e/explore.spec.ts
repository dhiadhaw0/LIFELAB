import { expect, test, type Browser, type Page } from "@playwright/test";
import { uniqueEmail } from "./mail";
import { PNG, signUpAndLogIn } from "./session";

test.skip(!process.env.E2E_BACKEND, "needs backend + Mailpit running (set E2E_BACKEND=1)");

type NewExperience = {
  title: string;
  kind?: "Place" | "Activity" | "Trip";
  status?: "Wishlist" | "Planned" | "Visited";
  location?: string;
  category?: string;
  start?: string;
  end?: string;
};

async function stranger(browser: Browser, baseURL: string) {
  const ctx = await browser.newContext({ baseURL });
  return { ctx, page: await ctx.newPage() };
}

/** Adds an experience through the form and lands on its page; returns its id. */
async function addExperience(page: Page, e: NewExperience) {
  await page.goto("/explore/new");
  const main = page.getByRole("main");
  await main.getByLabel("Title", { exact: true }).fill(e.title);
  if (e.kind) await main.getByLabel("Type").selectOption({ label: e.kind });
  if (e.status) await main.getByLabel("Status").selectOption({ label: e.status });
  if (e.location) await main.getByLabel("Location").fill(e.location);
  if (e.category) await main.getByLabel("Category").fill(e.category);
  if (e.start) await main.getByLabel("Start date").fill(e.start);
  if (e.end) await main.getByLabel("End date").fill(e.end);
  await main.getByRole("button", { name: "Save experience" }).click();
  await expect(page).toHaveURL(/\/explore\/[0-9a-f-]{36}$/);
  await expect(main.getByRole("heading", { level: 1, name: e.title })).toBeVisible();
  return page.url().split("/").pop()!;
}

async function addPhoto(page: Page) {
  const photos = page.getByRole("main").getByRole("region", { name: "Photos" });
  const before = await photos.getByRole("list", { name: "Experience photos" }).getByRole("listitem").count();
  await photos.getByLabel("Photo file").setInputFiles({ name: "a.png", mimeType: "image/png", buffer: PNG });
  await expect(photos.getByRole("list", { name: "Experience photos" }).getByRole("listitem")).toHaveCount(before + 1);
}

test("write down a place with its details, dates and coordinates, then rate it once visited", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");

  await page.goto("/explore");
  await expect(main.getByRole("heading", { level: 1, name: "Your journal" })).toBeVisible();
  await expect(main.getByText("Your journal is empty")).toBeVisible();

  await page.goto("/explore/new");
  await main.getByLabel("Title", { exact: true }).fill("Lisbon trip");
  await main.getByLabel("Type").selectOption({ label: "Trip" });
  await main.getByLabel("Location").fill("Lisbon, Portugal");
  await main.getByLabel("Category").fill("City break");
  await main.getByLabel("Start date").fill("2030-05-01");
  await main.getByLabel("End date").fill("2030-05-05");
  await main.getByLabel("Latitude").fill("38,7223");
  await main.getByLabel("Longitude").fill("-9.1393");
  await main.getByLabel("Story or description").fill("Tiles, trams and custard tarts");
  await main.getByLabel("Tips and recommendations").fill("Walk uphill first");
  await main.getByRole("button", { name: "Save experience" }).click();
  await expect(page).toHaveURL(/\/explore\/[0-9a-f-]{36}$/);

  // new experiences are private and sit on the wishlist
  await expect(main.getByRole("heading", { level: 1, name: "Lisbon trip" })).toBeVisible();
  await expect(main.getByLabel("Status")).toHaveValue("WISHLIST");
  await expect(main.getByText("Hoping for May 1, 2030 to May 5, 2030")).toBeVisible();
  await expect(main.getByText("38.7223° N, 9.1393° W")).toBeVisible();
  await expect(main.getByText("Walk uphill first")).toBeVisible();
  await expect(main.getByRole("link", { name: /View on OpenStreetMap/ })).toHaveAttribute("href", /openstreetmap\.org\/\?mlat=38\.7223&mlon=-9\.1393/);
  await expect(main.getByText("You can rate it once you have been.")).toBeVisible();
  await expect(main.getByText(/Only you can see this experience/)).toBeVisible();

  // a future date cannot be "visited": the server explains
  await main.getByLabel("Status").selectOption("DONE");
  await expect(main.getByText(/future/i).first()).toBeVisible();
  await expect(main.getByLabel("Status")).toHaveValue("WISHLIST");

  // move the dates into the past, then mark it as visited and rate it
  await main.getByRole("button", { name: "Edit details" }).click();
  await main.getByLabel("Start date").fill("2026-05-01");
  await main.getByLabel("End date").fill("2026-05-05");
  await main.getByRole("button", { name: "Save changes" }).click();
  await expect(main.getByText("Hoping for May 1, 2026 to May 5, 2026")).toBeVisible();
  await main.getByLabel("Status").selectOption("DONE");
  await expect(main.getByText("Visited May 1, 2026 to May 5, 2026")).toBeVisible();
  await main.getByRole("radio", { name: "4 stars" }).click();
  await expect(main.getByRole("radio", { name: "4 stars" })).toHaveAttribute("aria-checked", "true");
  await expect(main.getByRole("img", { name: "Rated 4 out of 5" })).toBeVisible();

  // everything else survived the rating
  await page.reload();
  await expect(main.getByText("Walk uphill first")).toBeVisible();
  await expect(main.getByText("38.7223° N, 9.1393° W")).toBeVisible();
  await expect(main.getByRole("img", { name: "Rated 4 out of 5" })).toBeVisible();
});

test("coordinates must come as a pair", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  await page.goto("/explore/new");
  await main.getByLabel("Title", { exact: true }).fill("Somewhere");
  await main.getByLabel("Latitude").fill("12.5");
  await main.getByRole("button", { name: "Save experience" }).click();
  await expect(main.getByText("Give both latitude and longitude, or neither")).toBeVisible();
  await expect(page).toHaveURL(/\/explore\/new$/);
  await main.getByLabel("Longitude").fill("200");
  await main.getByRole("button", { name: "Save experience" }).click();
  await expect(main.getByText("Longitude must be a number between -180 and 180")).toBeVisible();
});

test("photos: add, caption, choose the cover, see them in the gallery, delete", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  await addExperience(page, { title: "Alps hike", location: "Chamonix" });

  await expect(main.getByText("No photos yet")).toBeVisible();
  await addPhoto(page);
  await addPhoto(page);
  const photos = main.getByRole("list", { name: "Experience photos" });
  // the first photo is the cover until another one is chosen
  await expect(main.getByRole("img", { name: "Cover of Alps hike" })).toBeVisible();
  await expect(photos.getByText("Cover photo")).toHaveCount(1);

  const second = photos.getByRole("listitem").nth(1);
  await second.getByRole("button", { name: "Edit" }).click();
  await second.getByLabel("Caption").fill("Summit at dawn");
  await second.getByLabel("Use as the cover photo").check();
  await second.getByRole("button", { name: "Save photo" }).click();
  const captioned = photos.getByRole("listitem").filter({ hasText: "Summit at dawn" });
  await expect(captioned.getByText("Cover photo")).toBeVisible();
  await expect(photos.getByText("Cover photo")).toHaveCount(1);

  await page.goto("/explore/gallery");
  const gallery = main.getByRole("list", { name: "Photos" });
  await expect(gallery.getByRole("listitem")).toHaveCount(2);
  await expect(gallery.getByRole("img", { name: "Summit at dawn" })).toBeVisible();
  await gallery.getByRole("link").first().click();
  await expect(main.getByRole("heading", { level: 1, name: "Alps hike" })).toBeVisible();

  const first = main.getByRole("list", { name: "Experience photos" }).getByRole("listitem").first();
  await first.getByRole("button", { name: "Delete" }).click();
  await first.getByRole("button", { name: "Yes, delete photo" }).click();
  await expect(main.getByRole("list", { name: "Experience photos" }).getByRole("listitem")).toHaveCount(1);
});

test("share: a public page for strangers with its photos, private again takes it offline", async ({ page, request, browser, baseURL }) => {
  const email = uniqueEmail();
  await signUpAndLogIn(page, request, email, "Grace Hopper");
  const main = page.getByRole("main");
  const id = await addExperience(page, { title: "Sunday in Sintra", location: "Sintra", status: "Visited", start: "2026-02-01" });
  await addPhoto(page);

  // private by default: strangers get a 404, for the page and for the photo
  const first = await stranger(browser, baseURL!);
  expect((await first.page.goto(`/x/${id}`))!.status()).toBe(404);
  const photoUrl = await main.getByRole("img", { name: "Cover of Sunday in Sintra" }).getAttribute("src");
  expect((await first.page.request.get(photoUrl!)).status()).toBe(404);
  await first.ctx.close();

  // sharing asks first
  await main.getByRole("button", { name: "Make public" }).click();
  await expect(main.getByRole("group", { name: "Confirm sharing" })).toContainText("Anyone with the link");
  await main.getByRole("button", { name: "Yes, make it public" }).click();
  await expect(main.getByRole("link", { name: /View public page/ })).toBeVisible();

  const reader = await stranger(browser, baseURL!);
  const res = await reader.page.goto(`/x/${id}`);
  expect(res!.status()).toBe(200);
  await expect(reader.page.getByRole("heading", { level: 1, name: "Sunday in Sintra" })).toBeVisible();
  await expect(reader.page.getByText("Grace Hopper")).toBeVisible();
  await expect(reader.page.getByText("Sintra", { exact: true }).first()).toBeVisible();
  await expect(reader.page.getByRole("img", { name: "Cover of Sunday in Sintra" })).toBeVisible();
  expect((await reader.page.request.get(photoUrl!)).status()).toBe(200);
  // a reader gets no owner controls and no e-mail
  await expect(reader.page.getByRole("button", { name: "Edit details" })).toHaveCount(0);
  expect(await reader.page.content()).not.toContain(email);

  // private again: gone for the reader, photo included
  await main.getByRole("button", { name: "Make private" }).click();
  await expect(main.getByRole("button", { name: "Make public" })).toBeVisible();
  expect((await reader.page.goto(`/x/${id}`))!.status()).toBe(404);
  expect((await reader.page.request.get(photoUrl!)).status()).toBe(404);
  await reader.ctx.close();
});

test("the journal lists, filters, searches and sorts, and the dashboard shows recent experiences", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  await addExperience(page, { title: "Kyoto temples", status: "Wishlist", location: "Kyoto", category: "Culture" });
  await addExperience(page, { title: "Weekend in Porto", status: "Planned", location: "Porto", category: "City break", start: "2030-01-10" });
  await addExperience(page, { title: "Surf camp", kind: "Activity", status: "Visited", location: "Hossegor", category: "Beach", start: "2026-01-05" });

  await page.goto("/explore");
  const list = main.getByRole("list", { name: "Experiences" });
  await expect(list.getByRole("listitem")).toHaveCount(3);
  await expect(main.getByRole("region", { name: "Journal overview" })).toBeVisible();
  await expect(main.getByRole("region", { name: "Journal overview" }).getByText("On the wishlist")).toBeVisible();

  await main.getByRole("tab", { name: "Visited" }).click();
  await expect(list.getByRole("listitem")).toHaveCount(1);
  await expect(list.getByText("Surf camp")).toBeVisible();
  await main.getByRole("tab", { name: "All" }).click();

  await main.getByLabel("Type").selectOption({ label: "Activity" });
  await expect(list.getByRole("listitem")).toHaveCount(1);
  await main.getByLabel("Type").selectOption({ label: "Any type" });
  await expect(list.getByRole("listitem")).toHaveCount(3);

  await main.getByLabel("Category").selectOption({ label: "City break (1)" });
  await expect(list.getByRole("listitem")).toHaveCount(1);
  await expect(list.getByText("Weekend in Porto")).toBeVisible();
  await main.getByLabel("Category").selectOption({ label: "Any category" });

  await main.getByLabel("Search").fill("kyoto");
  await expect(list.getByRole("listitem")).toHaveCount(1);
  await main.getByLabel("Search").fill("zzz-nothing");
  await expect(main.getByText("Nothing matches those filters")).toBeVisible();
  await main.getByLabel("Search").fill("");

  await main.getByLabel("Sort by").selectOption({ label: "Title (A to Z)" });
  await expect(list.getByRole("listitem").first()).toContainText("Kyoto temples");

  // favourites
  await list.getByRole("link", { name: "Surf camp" }).click();
  await main.getByRole("button", { name: "Add to favourites" }).click();
  await expect(main.getByRole("button", { name: "Favourite" })).toHaveAttribute("aria-pressed", "true");
  await page.goto("/explore");
  await main.getByLabel("Favourites only").check();
  await expect(list.getByRole("listitem")).toHaveCount(1);
  await expect(list.getByText("Surf camp")).toBeVisible();

  await page.goto("/dashboard");
  await expect(main.getByText("Recent experiences")).toBeVisible();
  await expect(main.getByRole("link", { name: "Surf camp" })).toBeVisible();
});

test("deleting an experience asks first, and nobody else can open it", async ({ page, request, browser, baseURL }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  const id = await addExperience(page, { title: "Secret hideout" });

  const other = await stranger(browser, baseURL!);
  await signUpAndLogIn(other.page, request, uniqueEmail(), "Mallory");
  await other.page.goto(`/explore/${id}`);
  await expect(other.page.getByText("We cannot find that experience")).toBeVisible();
  await other.ctx.close();

  await main.getByRole("button", { name: "Delete experience" }).click();
  await main.getByRole("button", { name: "Yes, delete this experience" }).click();
  await expect(page).toHaveURL(/\/explore$/);
  await expect(main.getByText("Your journal is empty")).toBeVisible();
  await page.goto(`/explore/${id}`);
  await expect(main.getByText("We cannot find that experience")).toBeVisible();
});

test("capture the Explore screens", async ({ page, request }, info) => {
  test.skip(!process.env.E2E_SCREENSHOTS, "set E2E_SCREENSHOTS=<dir> to capture");
  const dir = process.env.E2E_SCREENSHOTS!;
  const main = page.getByRole("main");
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");

  await addExperience(page, { title: "Lisbon trip", kind: "Trip", status: "Visited", location: "Lisbon, Portugal", category: "City break", start: "2026-03-01", end: "2026-03-05" });
  await main.getByRole("radio", { name: "5 stars" }).click();
  await expect(main.getByRole("img", { name: "Rated 5 out of 5" })).toBeVisible();
  await addPhoto(page);
  await page.screenshot({ path: `${dir}/explore-experience-${info.project.name}.png`, fullPage: true });

  await addExperience(page, { title: "Kyoto temples", status: "Wishlist", location: "Kyoto", category: "Culture" });
  await addExperience(page, { title: "Weekend in Porto", status: "Planned", location: "Porto", category: "City break", start: "2030-01-10" });
  await page.goto("/explore");
  await expect(main.getByRole("list", { name: "Experiences" }).getByRole("listitem")).toHaveCount(3);
  await page.screenshot({ path: `${dir}/explore-journal-${info.project.name}.png`, fullPage: true });
});
