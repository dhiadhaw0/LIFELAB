import { describe, expect, it } from "vitest";
import { canSend } from "./types";

const ok = { text: "A paragraph", consent: true, maxInputChars: 100, remaining: 5 };

describe("canSend", () => {
  it("allows a text that is within the limit, agreed to, with allowance left", () => {
    expect(canSend(ok)).toEqual({ ok: true });
  });

  it("needs some text", () => {
    expect(canSend({ ...ok, text: "   \n " }).ok).toBe(false);
  });

  it("does not count surrounding blanks against the limit", () => {
    expect(canSend({ ...ok, text: ` ${"x".repeat(100)} ` }).ok).toBe(true);
    expect(canSend({ ...ok, text: "x".repeat(101) }).ok).toBe(false);
  });

  it("never sends without consent, which has to be given each time", () => {
    const v = canSend({ ...ok, consent: false });
    expect(v.ok).toBe(false);
    expect(!v.ok && v.reason).toContain("agree");
  });

  it("stops when today's allowance is used", () => {
    expect(canSend({ ...ok, remaining: 0 }).ok).toBe(false);
  });
});
