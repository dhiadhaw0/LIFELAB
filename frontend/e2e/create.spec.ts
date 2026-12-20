import { expect, test, type Page } from "@playwright/test";
import { uniqueEmail } from "./mail";
import { PNG, signUpAndLogIn } from "./session";

test.skip(!process.env.E2E_BACKEND, "needs backend + Mailpit running (set E2E_BACKEND=1)");

type NewProject = { title: string; category?: string; status?: "Planned" | "In progress" | "Paused" | "Completed"; budget?: string };

/** Creates a project through the form and lands on its page; returns its id. */
async function addProject(page: Page, p: NewProject) {
  await page.goto("/create/new");
  const main = page.getByRole("main");
  await main.getByLabel("Title", { exact: true }).fill(p.title);
  if (p.category) await main.getByLabel("Category").fill(p.category);
  if (p.status) await main.getByLabel("Status").selectOption({ label: p.status });
  if (p.budget) await main.getByLabel("Estimated budget").fill(p.budget);
  await main.getByRole("button", { name: "Create project" }).click();
  await expect(page).toHaveURL(/\/create\/[0-9a-f-]{36}$/);
  await expect(main.getByRole("heading", { level: 1, name: p.title })).toBeVisible();
  return page.url().split("/").pop()!;
}

async function addStep(page: Page, title: string, details?: string) {
  const steps = page.getByRole("main").getByRole("region", { name: "Steps" });
  await steps.getByLabel("New step").fill(title);
  if (details) await steps.getByLabel("Details (optional)").fill(details);
  await steps.getByRole("button", { name: "Add step" }).click();
  await expect(steps.getByRole("checkbox", { name: title })).toBeVisible();
}

test("create a project with a cover, follow its steps to the end and complete it", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");

  await page.goto("/create");
  await expect(main.getByRole("heading", { level: 1, name: "Your workshop" })).toBeVisible();
  await expect(main.getByText("Your workshop is empty")).toBeVisible();

  await page.goto("/create/new");
  await main.getByLabel("Title", { exact: true }).fill("Oak shelf");
  await main.getByLabel("Description").fill("A wall shelf for the hall");
  await main.getByLabel("Category").fill("Woodworking");
  await main.getByLabel("Difficulty").selectOption({ label: "Beginner" });
  await main.getByLabel("Estimated budget").fill("100,50");
  await main.getByLabel("Cover image file").setInputFiles({ name: "cover.png", mimeType: "image/png", buffer: PNG });
  await expect(main.getByRole("img", { name: "Current project cover" })).toBeVisible();
  await main.getByRole("button", { name: "Create project" }).click();
  await expect(page).toHaveURL(/\/create\/[0-9a-f-]{36}$/);

  // a new project is planned, at 0%
  await expect(main.getByRole("heading", { level: 1, name: "Oak shelf" })).toBeVisible();
  await expect(main.getByRole("img", { name: "Cover of Oak shelf" })).toBeVisible();
  await expect(main.getByText("€100.50").first()).toBeVisible();
  await expect(main.getByLabel("Status")).toHaveValue("PLANNED");
  await expect(main.getByRole("progressbar", { name: "Progress on Oak shelf" })).toHaveAttribute("aria-valuenow", "0");

  await addStep(page, "Cut the boards");
  await addStep(page, "Sand", "Start at 80 grit");
  await expect(main.getByText("Start at 80 grit")).toBeVisible();

  // ticking the first step starts the project and moves the bar
  await main.getByRole("checkbox", { name: "Cut the boards" }).click(); // follows the server, so no check()
  await expect(main.getByRole("checkbox", { name: "Cut the boards" })).toBeChecked();
  await expect(main.getByRole("progressbar", { name: "Progress on Oak shelf" })).toHaveAttribute("aria-valuenow", "50");
  await expect(main.getByLabel("Status")).toHaveValue("IN_PROGRESS");
  await expect(main.getByText("1 of 2 steps done").first()).toBeVisible();

  // finishing every step offers to complete the project
  await main.getByRole("checkbox", { name: "Sand" }).click();
  await expect(main.getByRole("progressbar", { name: "Progress on Oak shelf" })).toHaveAttribute("aria-valuenow", "100");
  await main.getByRole("button", { name: "Mark as completed" }).click();
  await expect(main.getByLabel("Status")).toHaveValue("COMPLETED");
  await expect(main.getByText("Completed", { exact: true }).first()).toBeVisible();

  // a step added afterwards reopens it
  await addStep(page, "Oil");
  await expect(main.getByLabel("Status")).toHaveValue("IN_PROGRESS");
  await expect(main.getByRole("progressbar", { name: "Progress on Oak shelf" })).toHaveAttribute("aria-valuenow", "67");

  await page.reload();
  await expect(main.getByLabel("Status")).toHaveValue("IN_PROGRESS");
  await expect(main.getByRole("checkbox", { name: "Cut the boards" })).toBeChecked();
  await expect(main.getByRole("checkbox", { name: "Oil" })).not.toBeChecked();
});

test("reorder, edit and delete steps", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Grace Hopper");
  const main = page.getByRole("main");
  await addProject(page, { title: "Vase" });
  await addStep(page, "Shape");
  await addStep(page, "Dry");
  await addStep(page, "Glaze");

  const steps = main.getByRole("region", { name: "Steps" });
  const titles = steps.getByRole("checkbox");
  await expect(titles).toHaveCount(3);
  await steps.getByRole("button", { name: "Move “Glaze” up" }).click();
  await expect(steps.getByRole("listitem").nth(1)).toContainText("Glaze");
  await page.reload();
  await expect(steps.getByRole("listitem").nth(1)).toContainText("Glaze");

  await steps.getByRole("button", { name: "Edit “Dry”" }).click();
  await steps.getByLabel("Step title").fill("Dry slowly");
  await steps.getByRole("button", { name: "Save step" }).click();
  await expect(steps.getByRole("checkbox", { name: "Dry slowly" })).toBeVisible();

  await steps.getByRole("listitem").filter({ hasText: "Shape" }).getByRole("button", { name: "Delete" }).click();
  await steps.getByRole("button", { name: "Yes, delete" }).click();
  await expect(steps.getByRole("checkbox")).toHaveCount(2);
});

test("track materials and tools against the budget", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Margaret Hamilton");
  const main = page.getByRole("main");
  await addProject(page, { title: "Bookcase", budget: "200" });
  const panel = main.getByRole("region", { name: "Materials and tools" });

  await panel.getByLabel("Name", { exact: true }).fill("Pine board");
  await panel.getByLabel("Quantity (optional)").fill("6 m");
  await panel.getByLabel("Cost (optional)").fill("45,90");
  await panel.getByRole("button", { name: "Add item" }).click();
  await expect(panel.getByRole("list", { name: "Materials" }).getByText("Pine board")).toBeVisible();

  await panel.getByLabel("Type").selectOption("TOOL");
  await panel.getByLabel("Name", { exact: true }).fill("Circular saw");
  await panel.getByRole("button", { name: "Add item" }).click();
  await expect(panel.getByRole("list", { name: "Tools" }).getByText("Circular saw")).toBeVisible();

  await expect(panel.getByText("Listed cost €45.90 of €200.00")).toBeVisible();
  await panel.getByRole("checkbox", { name: /Pine board/ }).click();
  await expect(panel.getByRole("checkbox", { name: /Pine board/ })).toBeChecked();
  await page.reload();
  await expect(panel.getByRole("checkbox", { name: /Pine board/ })).toBeChecked();

  await panel.getByRole("listitem").filter({ hasText: "Circular saw" }).getByRole("button", { name: "Delete" }).click();
  await panel.getByRole("button", { name: "Yes, delete" }).click();
  await expect(panel.getByText("Circular saw")).toHaveCount(0);
});

test("photos: add, caption, mark as finished piece, see them in the gallery, delete", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Katherine Johnson");
  const main = page.getByRole("main");
  await addProject(page, { title: "Cup" });
  await addStep(page, "Glazing");

  const photos = main.getByRole("region", { name: "Photos" });
  await expect(photos.getByText("No photos yet")).toBeVisible();
  await photos.getByLabel("Photo file").setInputFiles({ name: "wip.png", mimeType: "image/png", buffer: PNG });
  await expect(photos.getByRole("list", { name: "Project photos" }).getByRole("listitem")).toHaveCount(1);
  await photos.getByLabel("Photo file").setInputFiles({ name: "done.png", mimeType: "image/png", buffer: PNG });
  await expect(photos.getByRole("list", { name: "Project photos" }).getByRole("listitem")).toHaveCount(2);

  const first = photos.getByRole("listitem").first();
  await first.getByRole("button", { name: "Edit" }).click();
  await first.getByLabel("Caption").fill("First coat");
  await first.getByLabel("Step").selectOption({ label: "Glazing" });
  await first.getByLabel("Photo of the finished piece").check();
  await first.getByRole("button", { name: "Save photo" }).click();
  await expect(photos.getByText("First coat")).toBeVisible();
  await expect(photos.getByText("Finished piece")).toBeVisible();
  await expect(photos.getByText("Step: Glazing")).toBeVisible();

  await page.goto("/create/gallery");
  await expect(main.getByRole("heading", { level: 1, name: "Gallery" })).toBeVisible();
  const gallery = main.getByRole("list", { name: "Photos" });
  await expect(gallery.getByRole("listitem")).toHaveCount(2);
  await main.getByLabel("Only finished pieces").check();
  await expect(gallery.getByRole("listitem")).toHaveCount(1);
  await gallery.getByRole("link").click();
  await expect(page).toHaveURL(/\/create\/[0-9a-f-]{36}$/);

  const del = photos.getByRole("listitem").first();
  await del.getByRole("button", { name: "Delete" }).click();
  await del.getByRole("button", { name: "Yes, delete photo" }).click();
  await expect(photos.getByRole("list", { name: "Project photos" }).getByRole("listitem")).toHaveCount(1);
});

test("edit the details of a project, keeping its notes, and write the final result", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Hedy Lamarr");
  const main = page.getByRole("main");
  await addProject(page, { title: "Lamp", category: "Handmade objects" });

  await main.getByRole("textbox", { name: "Personal notes" }).fill("Use warm bulbs");
  await main.getByRole("button", { name: "Save notes" }).click();
  await expect(main.getByRole("button", { name: "Save notes" })).toBeDisabled();
  await main.getByRole("textbox", { name: "Final result" }).fill("It glows.");
  await main.getByRole("button", { name: "Save final result" }).click();
  await expect(main.getByRole("button", { name: "Save final result" })).toBeDisabled();

  await main.getByRole("button", { name: "Edit details" }).click();
  await expect(main.getByRole("heading", { level: 1, name: "Edit project" })).toBeVisible();
  await main.getByLabel("Title", { exact: true }).fill("Desk lamp");
  await main.getByLabel("Difficulty").selectOption({ label: "Intermediate" });
  await main.getByRole("button", { name: "Save changes" }).click();
  await expect(main.getByRole("heading", { level: 1, name: "Desk lamp" })).toBeVisible();

  await page.reload();
  await expect(main.getByRole("textbox", { name: "Personal notes" })).toHaveValue("Use warm bulbs");
  await expect(main.getByRole("textbox", { name: "Final result" })).toHaveValue("It glows.");
  await expect(main.getByText("Intermediate")).toBeVisible();
});

test("a hand-set percentage for a project without steps", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  await addProject(page, { title: "Mural", status: "In progress" });
  await expect(main.getByText("Add steps and the progress will follow them.")).toBeVisible();
  await main.getByLabel("Progress (%)").fill("101");
  await expect(main.getByText("Enter a whole number between 0 and 100.")).toBeVisible();
  await expect(main.getByRole("button", { name: "Save progress" })).toBeDisabled();
  await main.getByLabel("Progress (%)").fill("65");
  await main.getByRole("button", { name: "Save progress" }).click();
  await expect(main.getByRole("progressbar", { name: "Progress on Mural" })).toHaveAttribute("aria-valuenow", "65");
});

test("the workshop lists, filters and searches projects, and the dashboard shows the ones in progress", async ({ page, request }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Grace Hopper");
  const main = page.getByRole("main");
  await addProject(page, { title: "Oak shelf", category: "Woodworking", status: "In progress" });
  await addProject(page, { title: "Blue vase", category: "Ceramics" });
  await addProject(page, { title: "Cotton cushion", category: "Handmade objects", status: "Completed" });

  await page.goto("/create");
  const list = main.getByRole("list", { name: "Projects" });
  await expect(list.getByRole("listitem")).toHaveCount(3);
  await expect(main.getByRole("region", { name: "Workshop overview" })).toBeVisible();

  await main.getByRole("tab", { name: "In progress" }).click();
  await expect(list.getByRole("listitem")).toHaveCount(1);
  await expect(list.getByRole("link", { name: "Oak shelf" })).toBeVisible();
  await main.getByRole("tab", { name: "All" }).click();

  await main.getByLabel("Category").selectOption({ label: "Ceramics (1)" });
  await expect(list.getByRole("listitem")).toHaveCount(1);
  await expect(list.getByRole("link", { name: "Blue vase" })).toBeVisible();
  await main.getByLabel("Category").selectOption({ label: "Any category" });

  await main.getByLabel("Search").fill("cushion");
  await expect(list.getByRole("listitem")).toHaveCount(1);
  await main.getByLabel("Search").fill("nothing like this");
  await expect(main.getByText("No project matches those filters")).toBeVisible();

  await page.goto("/dashboard");
  const card = main.getByText("Current projects").locator("xpath=ancestor::*[contains(@class,'rounded-3xl')][1]");
  await expect(card.getByRole("link", { name: "Oak shelf" })).toBeVisible();
  await expect(card.getByRole("link", { name: "Blue vase" })).toHaveCount(0); // planned, not in progress
});

test("deleting a project asks first, and nobody else can open it", async ({ page, request, browser }) => {
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  const id = await addProject(page, { title: "Private work" });

  const other = await browser.newContext();
  const otherPage = await other.newPage();
  await signUpAndLogIn(otherPage, request, uniqueEmail(), "Bob Builder");
  await otherPage.goto(`/create/${id}`);
  await expect(otherPage.getByText("We cannot find that project")).toBeVisible();
  await other.close();

  await main.getByRole("button", { name: "Delete project" }).click();
  await main.getByRole("button", { name: "Yes, delete this project" }).click();
  await expect(page).toHaveURL(/\/create$/);
  await expect(main.getByText("Your workshop is empty")).toBeVisible();
  await page.goto(`/create/${id}`);
  await expect(page.getByText("We cannot find that project")).toBeVisible();
});

test("capture the Create screens", async ({ page, request }, info) => {
  test.skip(!process.env.E2E_SCREENSHOTS, "set E2E_SCREENSHOTS=<dir> to capture");
  const dir = process.env.E2E_SCREENSHOTS!;
  const main = page.getByRole("main");
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");

  const shelf = await addProject(page, { title: "Oak shelf", category: "Woodworking", status: "In progress", budget: "120" });
  await addStep(page, "Cut the boards", "Two 90 cm lengths");
  await addStep(page, "Sand");
  await addStep(page, "Oil and hang");
  await main.getByRole("checkbox", { name: "Cut the boards" }).click();
  await expect(main.getByRole("progressbar", { name: "Progress on Oak shelf" })).toHaveAttribute("aria-valuenow", "33");
  const materials = main.getByRole("region", { name: "Materials and tools" });
  await materials.getByLabel("Name", { exact: true }).fill("Oak board");
  await materials.getByLabel("Cost (optional)").fill("45");
  await materials.getByRole("button", { name: "Add item" }).click();
  await expect(materials.getByText("Oak board")).toBeVisible();
  await main.getByRole("region", { name: "Photos" }).getByLabel("Photo file").setInputFiles({ name: "a.png", mimeType: "image/png", buffer: PNG });
  await expect(main.getByRole("list", { name: "Project photos" }).getByRole("listitem")).toHaveCount(1);
  await page.screenshot({ path: `${dir}/create-project-${info.project.name}.png`, fullPage: true });

  await addProject(page, { title: "Blue vase", category: "Ceramics" });
  await addProject(page, { title: "Cotton cushion", category: "Handmade objects", status: "Completed" });
  await page.goto("/create");
  await expect(main.getByRole("list", { name: "Projects" }).getByRole("listitem")).toHaveCount(3);
  await page.screenshot({ path: `${dir}/create-workshop-${info.project.name}.png`, fullPage: true });

  await page.goto("/create/gallery");
  await expect(main.getByRole("list", { name: "Photos" }).getByRole("listitem")).toHaveCount(1);
  await page.screenshot({ path: `${dir}/create-gallery-${info.project.name}.png`, fullPage: true });
  void shelf;
});
