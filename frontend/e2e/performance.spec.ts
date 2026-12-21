import { expect, test, type Page } from "@playwright/test";
import { uniqueEmail } from "./mail";
import { signUpAndLogIn } from "./session";

test.skip(!process.env.E2E_BACKEND, "needs backend + Mailpit running (set E2E_BACKEND=1)");
test.skip(({ browserName }) => browserName !== "chromium", "uses the Chrome DevTools protocol for transfer sizes");

/**
 * Regression budgets, not a benchmark: a local production build, one browser, no network throttling. They are set with
 * room above what was measured (see docs/performance.md) so an accidental heavy import or a slow page is caught.
 */
const JS_BUDGET_KB = 450; // compressed JavaScript transferred by a cold first load of any page
const LCP_BUDGET_MS = 2500;
const CLS_BUDGET = 0.1;
/**
 * Known exception: /read measures 0.12 to 0.26 for a person with an empty library, because the reading dashboard shows a
 * placeholder while its numbers load and then disappears when there is nothing to show. Reserving space would hurt
 * everyone who does have books, so it is accepted and recorded in docs/performance.md.
 */
const CLS_EXCEPTIONS: Record<string, number> = { "/read": 0.3 };

type Metrics = { jsKb: number; allKb: number; requests: number; lcp: number; cls: number };

async function measure(page: Page, route: string, expectSelector = "main"): Promise<Metrics> {
  const cdp = await page.context().newCDPSession(page);
  await cdp.send("Network.enable");
  await cdp.send("Network.setCacheDisabled", { cacheDisabled: true });
  const urls = new Map<string, string>();
  let js = 0;
  let all = 0;
  let requests = 0;
  cdp.on("Network.responseReceived", (e: { requestId: string; response: { url: string; mimeType: string } }) => {
    urls.set(e.requestId, e.response.mimeType);
  });
  cdp.on("Network.loadingFinished", (e: { requestId: string; encodedDataLength: number }) => {
    const mime = urls.get(e.requestId) ?? "";
    all += e.encodedDataLength;
    requests += 1;
    if (mime.includes("javascript")) js += e.encodedDataLength;
  });
  await page.addInitScript(() => {
    (window as unknown as { __lcp: number; __cls: number }).__lcp = 0;
    (window as unknown as { __cls: number }).__cls = 0;
    new PerformanceObserver((l) => {
      for (const e of l.getEntries()) (window as unknown as { __lcp: number }).__lcp = e.startTime;
    }).observe({ type: "largest-contentful-paint", buffered: true });
    new PerformanceObserver((l) => {
      for (const e of l.getEntries() as unknown as { value: number; hadRecentInput: boolean }[]) {
        if (!e.hadRecentInput) (window as unknown as { __cls: number }).__cls += e.value;
      }
    }).observe({ type: "layout-shift", buffered: true });
  });
  await page.goto(route);
  await expect(page.locator(expectSelector).first()).toBeVisible();
  await page.waitForTimeout(1200);
  const { lcp, cls } = await page.evaluate(() => ({ lcp: (window as unknown as { __lcp: number }).__lcp, cls: (window as unknown as { __cls: number }).__cls }));
  await cdp.detach();
  return { jsKb: Math.round(js / 1024), allKb: Math.round(all / 1024), requests, lcp: Math.round(lcp), cls: Math.round(cls * 1000) / 1000 };
}

test("a cold first load stays light and quick on the public and the busiest pages", async ({ page, request }) => {
  const rows: string[] = [];
  const failures: string[] = [];
  const check = (label: string, m: Metrics) => {
    rows.push(`PERF ${label.padEnd(28)} js ${String(m.jsKb).padStart(4)} KB | total ${String(m.allKb).padStart(4)} KB | ${String(m.requests).padStart(3)} req | LCP ${String(m.lcp).padStart(4)} ms | CLS ${m.cls}`);
    if (m.jsKb > JS_BUDGET_KB) failures.push(`${label}: ${m.jsKb} KB of JavaScript (budget ${JS_BUDGET_KB})`);
    if (m.lcp > LCP_BUDGET_MS) failures.push(`${label}: LCP ${m.lcp} ms (budget ${LCP_BUDGET_MS})`);
    const clsBudget = CLS_EXCEPTIONS[label] ?? CLS_BUDGET;
    if (m.cls > clsBudget) failures.push(`${label}: layout shift ${m.cls} (budget ${clsBudget})`);
  };

  check("/ (landing)", await measure(page, "/"));
  check("/login", await measure(page, "/login"));
  await signUpAndLogIn(page, request, uniqueEmail(), "Ada Lovelace");
  for (const route of ["/dashboard", "/write", "/read", "/grow", "/inspire", "/search?q=test", "/stats", "/journey", "/connect"]) {
    check(route, await measure(page, route));
  }
  console.log("\n" + rows.join("\n"));
  expect(failures).toEqual([]);
});
