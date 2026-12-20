import { describe, expect, it } from "vitest";
import { resultHref, type SearchKind } from "./types";

describe("resultHref", () => {
  it("opens every kind where it lives", () => {
    const id = "x1";
    const cases: [SearchKind, string][] = [
      ["ARTICLE", "/write/x1"],
      ["JOURNAL_ENTRY", "/write/x1"],
      ["BOOK", "/read/x1"],
      ["LINK", "/read/links"],
      ["PROJECT", "/create/x1"],
      ["EXPERIENCE", "/explore/x1"],
      ["GOAL", "/grow/goals/x1"],
      ["GROW_ENTRY", "/grow/journal"],
      ["IDEA", "/inspire"],
      ["CHALLENGE", "/inspire/challenges/x1"],
    ];
    for (const [kind, href] of cases) expect(resultHref({ kind, id })).toBe(href);
  });

  it("opens a note or a quote on its book", () => {
    expect(resultHref({ kind: "QUOTE", id: "n1", parentId: "b1" })).toBe("/read/b1");
    expect(resultHref({ kind: "NOTE", id: "n1", parentId: "b1" })).toBe("/read/b1");
  });
});
