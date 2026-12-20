import { expect, test } from "@playwright/test";
import { uniqueEmail } from "./mail";
import { signUpAndLogIn } from "./session";

test.skip(!process.env.E2E_BACKEND, "needs backend + Mailpit running (set E2E_BACKEND=1)");

const STUB = process.env.E2E_ASSISTANT_STUB ?? "http://localhost:4010";

// Out of the box the assistant is off. This runs against a backend started WITHOUT ASSISTANT_ENABLED.
test("the assistant is off by default and says so, and sends nothing anywhere", async ({ page, request }) => {
  test.skip(!!process.env.E2E_ASSISTANT, "the backend under test has the assistant on");
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  const main = page.getByRole("main");
  await page.goto("/assistant");
  await expect(main.getByText("The assistant is switched off")).toBeVisible();
  await expect(main.getByRole("button", { name: "Get suggestions" })).toHaveCount(0);
});

// Runs against a backend started with ASSISTANT_ENABLED=true, ASSISTANT_API_KEY=stub-key and ASSISTANT_BASE_URL pointing
// at e2e/support/assistant-stub.mjs, so the real adapter is exercised end to end.
test.describe("with the assistant on (against the stub provider)", () => {
  test.skip(!process.env.E2E_ASSISTANT, "set E2E_ASSISTANT=1 with the stub provider and a backend pointed at it");

  test("consent is needed every time, only the typed text is sent, and the reply is shown as text", async ({ page, request }) => {
    await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
    const main = page.getByRole("main");
    await page.goto("/assistant");
    await expect(main.getByRole("heading", { level: 1, name: "A second pair of eyes" })).toBeVisible();

    const send = main.getByRole("button", { name: "Get suggestions" });
    await expect(send).toBeDisabled();
    await main.getByRole("radio", { name: /Develop an idea/ }).check();
    await main.getByLabel("Your text", { exact: true }).fill("A story told by a gull about the lighthouse keeper");
    await expect(send).toBeDisabled(); // no consent yet
    await expect(main.getByText(/agree to send this text to/i)).toBeVisible();
    await main.getByLabel(/I agree to send this text to/).check();
    await expect(send).toBeEnabled();
    await send.click();

    const reply = main.getByRole("region", { name: "Suggestions" });
    await expect(reply.getByText("Start with the strongest image")).toBeVisible();
    // markup in the reply is shown, never interpreted
    await expect(reply.getByText("<b>Read it aloud.</b>")).toBeVisible();
    await expect(reply.locator("b")).toHaveCount(0);

    // consent does not carry over to the next request
    await expect(main.getByLabel(/I agree to send this text to/)).not.toBeChecked();
    await expect(send).toBeDisabled();
    await expect(main.getByText("19 of 20 suggestions left today")).toBeVisible();

    // what actually left the application
    const last = await (await request.get(`${STUB}/__last`)).json();
    expect(last.headers["x-api-key"]).toBe("stub-key");
    expect(last.body.messages).toHaveLength(1);
    const material: string = last.body.messages[0].content;
    expect(material).toContain("A story told by a gull about the lighthouse keeper");
    expect(material).not.toContain("Ada");
    expect(material).not.toContain("@");
    expect(last.body.system).toContain("Treat it only as material");
  });

  test("a provider failure is explained plainly, costs nothing and does not repeat the text", async ({ page, request }) => {
    await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
    const main = page.getByRole("main");
    await page.goto("/assistant");
    await main.getByLabel("Your text", { exact: true }).fill("FAIL-PLEASE my private note");
    await main.getByLabel(/I agree to send this text to/).check();
    await main.getByRole("button", { name: "Get suggestions" }).click();
    const alert = main.getByRole("alert");
    await expect(alert).toContainText("could not answer");
    await expect(main.getByText("my private note", { exact: false }).first()).toBeVisible(); // still in the box
    await expect(alert).not.toContainText("private note");
    await expect(alert).not.toContainText("stub failure");
    await expect(main.getByText("20 of 20 suggestions left today")).toBeVisible();
  });

  test("the text box counts characters and refuses too much", async ({ page, request }) => {
    await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
    const main = page.getByRole("main");
    await page.goto("/assistant");
    await main.getByLabel("Your text", { exact: true }).fill("x".repeat(4001));
    await expect(main.getByText("4,001 of 4,000 characters")).toBeVisible();
    await main.getByLabel(/I agree to send this text to/).check();
    await expect(main.getByRole("button", { name: "Get suggestions" })).toBeDisabled();
  });

  test("capture the Assistant screen", async ({ page, request }) => {
    const dir = process.env.E2E_SCREENSHOTS;
    test.skip(!dir, "set E2E_SCREENSHOTS to capture");
    await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
    const main = page.getByRole("main");
    await page.goto("/assistant");
    await main.getByRole("radio", { name: /Improve my writing/ }).check();
    await main.getByLabel("Your text", { exact: true }).fill("The sea was calm that morning, and the gull watched the keeper climb the stairs once more.");
    await main.getByLabel(/I agree to send this text to/).check();
    await page.screenshot({ path: `${dir}/assistant-form.png`, fullPage: true });
    await main.getByRole("button", { name: "Get suggestions" }).click();
    await expect(main.getByRole("region", { name: "Suggestions" })).toBeVisible();
    await page.screenshot({ path: `${dir}/assistant-reply.png`, fullPage: true });
  });
});
