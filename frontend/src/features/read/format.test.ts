import { describe, expect, it } from "vitest";
import { formatDay, monthLabel, pageProgress, plural } from "./format";

describe("formatDay", () => {
  it("keeps the calendar day whatever the timezone (date-only values are not UTC instants)", () => {
    expect(formatDay("2026-03-01")).toBe("Mar 1, 2026");
    expect(formatDay("2026-12-31")).toBe("Dec 31, 2026");
  });
});

describe("monthLabel", () => {
  it("shortens a year-month", () => {
    expect(monthLabel("2026-01")).toBe("Jan");
    expect(monthLabel("2025-11")).toBe("Nov");
  });
});

describe("plural", () => {
  it("agrees with the number and groups thousands", () => {
    expect(plural(1, "book")).toBe("1 book");
    expect(plural(0, "book")).toBe("0 books");
    expect(plural(1200, "page")).toBe("1,200 pages");
  });
});

describe("pageProgress", () => {
  it("describes known and unknown lengths", () => {
    expect(pageProgress(120, 300)).toBe("120 of 300 pages");
    expect(pageProgress(40)).toBe("Page 40");
    expect(pageProgress(0)).toBe("Not started");
  });
});
