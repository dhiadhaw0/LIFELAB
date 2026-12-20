import { describe, expect, it } from "vitest";
import { groupByMonth, monthName, monthTitle, yearRange } from "./format";
import { momentHref } from "./types";

describe("journey formatting", () => {
  it("titles months", () => {
    expect(monthTitle("2026-03")).toBe("March 2026");
    expect(monthTitle("2026-03-14")).toBe("March 2026");
    expect(monthName(1)).toBe("January");
  });
  it("gives the bounds of a year", () => {
    expect(yearRange(2024)).toEqual({ from: "2024-01-01", to: "2024-12-31" });
  });
  it("groups consecutive moments under their month, keeping order", () => {
    const groups = groupByMonth([{ date: "2026-03-20" }, { date: "2026-03-02" }, { date: "2026-02-11" }, { date: "2025-03-01" }]);
    expect(groups.map((g) => [g.month, g.items.length])).toEqual([
      ["2026-03", 2],
      ["2026-02", 1],
      ["2025-03", 1],
    ]);
  });
});

describe("momentHref", () => {
  it("links each milestone to the thing it is about", () => {
    expect(momentHref({ kind: "ARTICLE_PUBLISHED", id: "a" })).toBe("/p/a");
    expect(momentHref({ kind: "BOOK_FINISHED", id: "b" })).toBe("/read/b");
    expect(momentHref({ kind: "PROJECT_COMPLETED", id: "c" })).toBe("/create/c");
    expect(momentHref({ kind: "EXPERIENCE_VISITED", id: "d" })).toBe("/explore/d");
    expect(momentHref({ kind: "GOAL_ACHIEVED", id: "e" })).toBe("/grow/goals/e");
    expect(momentHref({ kind: "WIN_NOTED", id: "f" })).toBe("/grow/journal");
  });
  it("has no link for a life moment, which is edited in place", () => {
    expect(momentHref({ kind: "LIFE_MOMENT", id: "g" })).toBeUndefined();
  });
});
