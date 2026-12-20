import { describe, expect, it } from "vitest";
import { addDays, formatMinutes, isoDay, lastDays, mondayOf, relativeDay, weekProgress } from "./format";

describe("grow dates", () => {
  it("formats a local date without UTC drift", () => {
    expect(isoDay(new Date(2026, 2, 1, 23, 59))).toBe("2026-03-01");
    expect(isoDay(new Date(2026, 0, 5, 0, 1))).toBe("2026-01-05");
  });
  it("adds days across months and years", () => {
    expect(addDays("2026-02-28", 1)).toBe("2026-03-01");
    expect(addDays("2026-01-01", -1)).toBe("2025-12-31");
  });
  it("finds the Monday of a week", () => {
    expect(mondayOf("2026-03-04")).toBe("2026-03-02"); // Wednesday
    expect(mondayOf("2026-03-02")).toBe("2026-03-02"); // Monday
    expect(mondayOf("2026-03-08")).toBe("2026-03-02"); // Sunday
  });
  it("lists the last days oldest first", () => {
    expect(lastDays("2026-03-03", 3)).toEqual(["2026-03-01", "2026-03-02", "2026-03-03"]);
  });
  it("names today and yesterday", () => {
    expect(relativeDay("2026-03-03", "2026-03-03")).toBe("Today");
    expect(relativeDay("2026-03-02", "2026-03-03")).toBe("Yesterday");
    expect(relativeDay("2026-03-01", "2026-03-03")).toBe("Mar 1, 2026");
  });
});

describe("grow wording", () => {
  it("formats minutes", () => {
    expect(formatMinutes(45)).toBe("45 min");
    expect(formatMinutes(60)).toBe("1 h");
    expect(formatMinutes(90)).toBe("1 h 30 min");
  });
  it("formats week progress", () => {
    expect(weekProgress(3, 5)).toBe("3 of 5 days this week");
    expect(weekProgress(0, 1)).toBe("0 of 1 day this week");
  });
});
