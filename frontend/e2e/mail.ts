import type { APIRequestContext } from "@playwright/test";

const MAILPIT = process.env.MAILPIT_URL ?? "http://localhost:8025";

/** Polls Mailpit (the dev SMTP catcher) for the newest message to `to` and returns its text body. */
export async function waitForMail(request: APIRequest, to: string, subjectContains: string): Promise<string> {
  const deadline = Date.now() + 15_000;
  while (Date.now() < deadline) {
    const res = await request.get(`${MAILPIT}/api/v1/search`, { params: { query: `to:${to}` } });
    if (res.ok()) {
      const { messages } = (await res.json()) as { messages: { ID: string; Subject: string }[] };
      const hit = messages.find((m) => m.Subject.includes(subjectContains));
      if (hit) {
        const full = await request.get(`${MAILPIT}/api/v1/message/${hit.ID}`);
        return ((await full.json()) as { Text: string }).Text;
      }
    }
    await new Promise((r) => setTimeout(r, 400));
  }
  throw new Error(`No e-mail containing "${subjectContains}" arrived for ${to}`);
}

type APIRequest = APIRequestContext;

/** Extracts the first LIFELAB link (path + query) from a mail body. */
export function linkFrom(body: string): string {
  const m = body.match(/https?:\/\/[^\s]+\/(?:verify-email|reset-password)\?token=[A-Za-z0-9_-]+/);
  if (!m) throw new Error(`No link found in mail:\n${body}`);
  const url = new URL(m[0]);
  return url.pathname + url.search;
}

export function uniqueEmail() {
  return `e2e-${Date.now()}-${Math.random().toString(36).slice(2, 8)}@example.com`;
}
