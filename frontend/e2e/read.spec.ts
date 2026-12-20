import { expect, test, type Page } from "@playwright/test";
import { uniqueEmail } from "./mail";
import { PNG, signUpAndLogIn } from "./session";

test.skip(!process.env.E2E_BACKEND, "needs backend + Mailpit running (set E2E_BACKEND=1)");

type NewBook = { title: string; author?: string; category?: string; pages?: string; status?: "Want to read" | "Reading" | "Completed" };

/** Adds a book through the form and lands on its page; returns its id. */
async function addBook(page: Page, b: NewBook) {
  await page.goto("/read/new");
  const main = page.getByRole("main");
  await main.getByLabel("Title", { exact: true }).fill(b.title);
  if (b.author) await main.getByLabel("Author").fill(b.author);
  if (b.category) await main.getByLabel("Category").fill(b.category);
  if (b.pages) await main.getByLabel("Pages").fill(b.pages);
  if (b.status) await main.getByLabel("Status").selectOption({ label: b.status });
  await main.getByRole("button", { name: "Add to library" }).click();
  await expect(page).toHaveURL(/\/read\/[0-9a-f-]{36}$/);
  await expect(main.getByRole("heading", { level: 1, name: b.title })).toBeVisible();
  return page.url().split("/").pop()!;
}

test("add a book with a cover, follow it to the last page, rate and review it", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");

  await page.goto("/read");
  await expect(main.getByRole("heading", { level: 1, name: "Your library" })).toBeVisible();
  await expect(main.getByText("Your library is empty")).toBeVisible();

  await page.goto("/read/new");
  await main.getByLabel("Title", { exact: true }).fill("Dune");
  await main.getByLabel("Author").fill("Frank Herbert");
  await main.getByLabel("Category").fill("Sci-Fi");
  await main.getByLabel("Pages").fill("400");
  await main.getByLabel("Cover image file").setInputFiles({ name: "cover.png", mimeType: "image/png", buffer: PNG });
  await expect(main.getByRole("img", { name: "Current book cover" })).toBeVisible();
  await main.getByRole("button", { name: "Add to library" }).click();
  await expect(page).toHaveURL(/\/read\/[0-9a-f-]{36}$/);

  // a new book is "Want to read" with no progress
  await expect(main.getByRole("heading", { level: 1, name: "Dune" })).toBeVisible();
  await expect(main.getByRole("img", { name: "Cover of Dune" })).toBeVisible();
  await expect(main.getByLabel("Status")).toHaveValue("PLANNED");

  // reading the first pages starts the book
  await main.getByLabel("Current page").fill("100");
  await main.getByRole("button", { name: "Save progress" }).click();
  await expect(main.getByRole("progressbar", { name: "Progress in Dune" })).toHaveAttribute("aria-valuenow", "25");
  await expect(main.getByLabel("Status")).toHaveValue("READING");
  await expect(main.getByText(/^Started /)).toBeVisible();

  // a page beyond the end is refused before it is sent
  await main.getByLabel("Current page").fill("401");
  await expect(main.getByText("Enter a page between 0 and 400.")).toBeVisible();
  await expect(main.getByRole("button", { name: "Save progress" })).toBeDisabled();

  // the last page finishes the book
  await main.getByLabel("Current page").fill("400");
  await main.getByRole("button", { name: "Save progress" }).click();
  await expect(main.getByLabel("Status")).toHaveValue("COMPLETED");
  await expect(main.getByRole("progressbar", { name: "Progress in Dune" })).toHaveAttribute("aria-valuenow", "100");
  await expect(main.getByText(/^Finished /)).toBeVisible();

  await main.getByRole("radio", { name: "4 stars" }).click();
  await expect(main.getByRole("radio", { name: "4 stars" })).toBeChecked();
  await main.getByRole("textbox", { name: "Review" }).fill("A patient, enormous book.");
  await main.getByRole("button", { name: "Save review" }).click();
  await expect(main.getByRole("button", { name: "Save review" })).toBeDisabled();

  // everything survives a reload, and the rating can be taken back
  await page.reload();
  await expect(main.getByLabel("Status")).toHaveValue("COMPLETED");
  await expect(main.getByRole("radio", { name: "4 stars" })).toBeChecked();
  await expect(main.getByRole("textbox", { name: "Review" })).toHaveValue("A patient, enormous book.");
  await main.getByRole("radio", { name: "4 stars" }).click();
  await expect(main.getByRole("radio", { name: "4 stars" })).not.toBeChecked();
});

test("edit the details of a book, keeping its rating", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Grace Hopper");
  const main = page.getByRole("main");
  await addBook(page, { title: "Emma", author: "Jane Austen", pages: "500" });
  await main.getByRole("radio", { name: "5 stars" }).click();
  await expect(main.getByRole("radio", { name: "5 stars" })).toBeChecked();

  await main.getByRole("button", { name: "Edit details" }).click();
  await expect(main.getByRole("heading", { level: 1, name: "Edit book" })).toBeVisible();
  await main.getByLabel("Title", { exact: true }).fill("Emma (annotated)");
  await main.getByLabel("Pages").fill("0");
  await main.getByRole("button", { name: "Save changes" }).click();
  await expect(main.getByText("Pages must be between 1 and 100,000")).toBeVisible();
  await main.getByLabel("Pages").fill("520");
  await main.getByRole("button", { name: "Save changes" }).click();

  await expect(main.getByRole("heading", { level: 1, name: "Emma (annotated)" })).toBeVisible();
  await expect(main.getByRole("radio", { name: "5 stars" })).toBeChecked();
});

test("notes and quotations: add, filter, edit and delete", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  await addBook(page, { title: "Walden", pages: "300" });
  const panel = main.getByRole("region", { name: "Notes and quotations" });

  await expect(panel.getByText("Nothing saved yet")).toBeVisible();

  await panel.getByLabel("Type").selectOption("QUOTE");
  await panel.getByLabel("Text").fill("I went to the woods because I wished to live deliberately.");
  await panel.getByLabel("Page (optional)").fill("90");
  await panel.getByRole("button", { name: "Add", exact: true }).click();
  await expect(panel.getByText("I went to the woods because I wished to live deliberately.")).toBeVisible();
  await expect(panel.getByText("Page 90")).toBeVisible();

  await panel.getByLabel("Type").selectOption("NOTE");
  await panel.getByLabel("Text").fill("Compare with the essay on civil disobedience.");
  await panel.getByRole("button", { name: "Add", exact: true }).click();
  await expect(panel.getByText("Compare with the essay on civil disobedience.")).toBeVisible();

  // an empty note is refused
  await panel.getByRole("button", { name: "Add", exact: true }).click();
  await expect(panel.getByText("Write something first")).toBeVisible();

  await panel.getByRole("tab", { name: "Quotations" }).click();
  await expect(panel.getByText("Compare with the essay on civil disobedience.")).toBeHidden();
  await expect(panel.getByText("I went to the woods")).toBeVisible();
  await panel.getByRole("tab", { name: "All" }).click();

  await panel.getByRole("button", { name: "Edit" }).first().click();
  await panel.getByLabel("Text").last().fill("Edited thought.");
  await panel.getByRole("button", { name: "Save", exact: true }).click();
  await expect(panel.getByText("Edited thought.")).toBeVisible();

  await panel.getByRole("button", { name: "Delete" }).first().click();
  await panel.getByRole("button", { name: "Yes, delete" }).click();
  await expect(panel.getByText("Edited thought.")).toBeHidden();
});

test("filter and search the library", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  await addBook(page, { title: "Alpha Tales", author: "Zed", category: "Fiction", status: "Reading", pages: "100" });
  await addBook(page, { title: "Beta Facts", author: "Yan", category: "History", status: "Want to read" });
  await addBook(page, { title: "Gamma Notes", author: "Xi", category: "Fiction", status: "Completed", pages: "50" });

  await page.goto("/read");
  const books = main.getByRole("list", { name: "Books" });
  await expect(books.getByRole("link")).toHaveCount(3);

  await main.getByRole("tab", { name: "Reading" }).click();
  await expect(books.getByRole("link")).toHaveText(["Alpha Tales"]);
  await main.getByRole("tab", { name: "All" }).click();

  await main.getByLabel("Search").fill("facts");
  await expect(books.getByRole("link")).toHaveText(["Beta Facts"]);
  await main.getByLabel("Search").fill("xi"); // matches the author
  await expect(books.getByRole("link")).toHaveText(["Gamma Notes"]);
  await main.getByLabel("Search").fill("nothing like this");
  await expect(main.getByText("No book matches those filters")).toBeVisible();
  await main.getByLabel("Search").fill("");

  await main.getByLabel("Category").selectOption("Fiction");
  await expect(books.getByRole("link")).toHaveCount(2);
  await main.getByLabel("Sort by").selectOption("title");
  await expect(books.getByRole("link")).toHaveText(["Alpha Tales", "Gamma Notes"]);
});

test("the dashboards show what you are reading", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  await addBook(page, { title: "Middlemarch", status: "Reading", pages: "800" });
  await main.getByLabel("Current page").fill("200");
  await main.getByRole("button", { name: "Save progress" }).click();
  await expect(main.getByRole("progressbar", { name: "Progress in Middlemarch" })).toHaveAttribute("aria-valuenow", "25");

  await page.goto("/read");
  const dash = main.getByRole("region", { name: "Reading dashboard" });
  await expect(dash.getByText("Reading now", { exact: true })).toBeVisible();
  await expect(dash.getByRole("link", { name: "Middlemarch" })).toBeVisible();
  await expect(dash.getByText("200", { exact: false }).first()).toBeVisible(); // pages in 30 days

  await page.goto("/dashboard");
  await expect(main.getByText("Currently reading")).toBeVisible();
  await expect(main.getByRole("link", { name: "Middlemarch" })).toBeVisible();
});

test("reading lists: create, add books, reorder, remove, delete", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  const first = await addBook(page, { title: "First Book" });
  const second = await addBook(page, { title: "Second Book" });

  await page.goto("/read/lists");
  await main.getByLabel("List name").fill("Summer");
  await main.getByLabel("Description (optional)").fill("Beach reads");
  await main.getByRole("button", { name: "Create list" }).click();
  await expect(main.getByRole("link", { name: /Summer/ })).toBeVisible();

  // a second list with the same name (any case) is refused
  await main.getByLabel("List name").fill("summer");
  await main.getByRole("button", { name: "Create list" }).click();
  await expect(main.getByText("You already have a list with that name.")).toBeVisible();

  for (const id of [first, second]) {
    await page.goto(`/read/${id}`);
    await main.getByLabel("Add to a reading list").selectOption({ label: "Summer" });
    await main.getByRole("button", { name: "Add to list" }).click();
    await expect(main.getByText("Added to Summer.")).toBeVisible();
  }

  await page.goto("/read/lists");
  await expect(main.getByRole("link", { name: /Summer/ })).toContainText("2 books");
  await main.getByRole("link", { name: /Summer/ }).click();
  const titles = main.getByRole("list", { name: "Books in Summer" }).getByRole("link");
  await expect(titles).toHaveText(["First Book", "Second Book"]);

  await main.getByRole("button", { name: "Move Second Book up" }).click();
  await expect(titles).toHaveText(["Second Book", "First Book"]);
  await page.reload();
  await expect(titles).toHaveText(["Second Book", "First Book"]);

  await main.getByRole("button", { name: "Remove Second Book from this list" }).click();
  await expect(titles).toHaveText(["First Book"]);

  await main.getByRole("button", { name: "Rename" }).click();
  await main.getByLabel("List name").fill("Winter");
  await main.getByRole("button", { name: "Save", exact: true }).click();
  await expect(main.getByRole("heading", { level: 1, name: "Winter" })).toBeVisible();

  await main.getByRole("button", { name: "Delete list" }).click();
  await main.getByRole("button", { name: "Yes, delete this list" }).click();
  await expect(page).toHaveURL(/\/read\/lists$/);
  await expect(main.getByText("No reading lists yet")).toBeVisible();

  // the books themselves are untouched
  await page.goto(`/read/${first}`);
  await expect(main.getByRole("heading", { level: 1, name: "First Book" })).toBeVisible();
});

test("saved links: only web addresses, opened safely, marked read, removed", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  await page.goto("/read/links");
  await expect(main.getByText("No saved links yet")).toBeVisible();

  await main.getByLabel("Link", { exact: true }).fill("javascript:alert(1)");
  await main.getByRole("button", { name: "Save link" }).click();
  await expect(main.getByText("Enter a full web address starting with http:// or https://")).toBeVisible();

  await main.getByLabel("Link", { exact: true }).fill("https://www.example.com/long-read");
  await main.getByLabel("Note (optional)").fill("for the weekend");
  await main.getByRole("button", { name: "Save link" }).click();
  const link = main.getByRole("link", { name: /example\.com/ }).first();
  await expect(link).toBeVisible();
  await expect(link).toHaveAttribute("href", "https://www.example.com/long-read");
  await expect(link).toHaveAttribute("target", "_blank");
  await expect(link).toHaveAttribute("rel", /noopener/);
  await expect(link).toHaveAttribute("rel", /noreferrer/);
  await expect(main.getByText("for the weekend")).toBeVisible();

  // saving the same address again is refused
  await main.getByLabel("Link", { exact: true }).fill("https://www.example.com/long-read");
  await main.getByRole("button", { name: "Save link" }).click();
  await expect(main.getByText("You have already saved that link.")).toBeVisible();

  await main.getByRole("button", { name: "Mark as read" }).click();
  await expect(main.getByRole("button", { name: "Mark as to read" })).toBeVisible();
  await main.getByRole("tab", { name: "To read" }).click();
  await expect(main.getByText("Nothing here")).toBeVisible();
  await main.getByRole("tab", { name: "Read", exact: true }).click();
  await expect(link).toBeVisible();

  await main.getByRole("button", { name: "Remove" }).click();
  await main.getByRole("button", { name: "Yes, remove" }).click();
  await expect(link).toBeHidden();
});

test("another reader cannot open your book or list", async ({ page, request, browser, baseURL }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const bookId = await addBook(page, { title: "Private reading" });
  await page.goto("/read/lists");
  await page.getByRole("main").getByLabel("List name").fill("Secret list");
  await page.getByRole("main").getByRole("button", { name: "Create list" }).click();
  await page.getByRole("main").getByRole("link", { name: /Secret list/ }).click();
  await expect(page).toHaveURL(/\/read\/lists\/[0-9a-f-]{36}$/);
  const listId = page.url().split("/").pop()!;

  const ctx = await browser.newContext({ baseURL });
  const other = await ctx.newPage();
  await signUpAndLogIn(other, request, uniqueEmail(), "Bob Builder");
  await other.goto(`/read/${bookId}`);
  await expect(other.getByRole("main").getByText("We cannot find that book")).toBeVisible();
  await expect(other.getByText("Private reading")).toBeHidden();
  await other.goto(`/read/lists/${listId}`);
  await expect(other.getByRole("main").getByText("We cannot find that list")).toBeVisible();
  await other.goto("/read");
  await expect(other.getByRole("main").getByText("Your library is empty")).toBeVisible();
  await ctx.close();
});

test("deleting a book asks first and removes it from the library", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  const id = await addBook(page, { title: "Disposable" });
  await main.getByRole("button", { name: "Delete book" }).click();
  await expect(page).toHaveURL(new RegExp(`/read/${id}$`)); // not yet
  await main.getByRole("button", { name: "Yes, delete this book" }).click();
  await expect(page).toHaveURL(/\/read$/);
  await expect(main.getByText("Your library is empty")).toBeVisible();
  await page.goto(`/read/${id}`);
  await expect(main.getByText("We cannot find that book")).toBeVisible();
});

test("capture the Read screens", async ({ page, request }, info) => {
  test.skip(!process.env.E2E_SCREENSHOTS, "set E2E_SCREENSHOTS=<dir> to capture");
  const dir = process.env.E2E_SCREENSHOTS!;
  const main = page.getByRole("main");
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");

  const dune = await addBook(page, { title: "Dune", author: "Frank Herbert", category: "Sci-Fi", status: "Reading", pages: "400" });
  await main.getByLabel("Current page").fill("160");
  await main.getByRole("button", { name: "Save progress" }).click();
  await expect(main.getByRole("progressbar", { name: "Progress in Dune" })).toHaveAttribute("aria-valuenow", "40");
  await addBook(page, { title: "Emma", author: "Jane Austen", category: "Classics", status: "Completed", pages: "500" });
  await main.getByRole("radio", { name: "5 stars" }).click();
  await expect(main.getByRole("radio", { name: "5 stars" })).toBeChecked();
  await addBook(page, { title: "Walden", author: "Henry David Thoreau", category: "Essays" });

  await page.goto(`/read/${dune}`);
  const panel = main.getByRole("region", { name: "Notes and quotations" });
  await panel.getByLabel("Type").selectOption("QUOTE");
  await panel.getByLabel("Text").fill("Fear is the mind-killer.");
  await panel.getByRole("button", { name: "Add", exact: true }).click();
  await expect(panel.getByText("Fear is the mind-killer.")).toBeVisible();
  await page.screenshot({ path: `${dir}/read-book-${info.project.name}.png`, fullPage: true });

  await page.goto("/read");
  await expect(main.getByRole("list", { name: "Books" }).getByRole("link")).toHaveCount(3);
  await page.screenshot({ path: `${dir}/read-library-${info.project.name}.png`, fullPage: true });

  await page.goto("/dashboard");
  await expect(main.getByRole("link", { name: "Dune" })).toBeVisible();
  await page.screenshot({ path: `${dir}/read-dashboard-${info.project.name}.png`, fullPage: true });
});
