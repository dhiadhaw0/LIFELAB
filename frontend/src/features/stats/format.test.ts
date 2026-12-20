import { describe, expect, it } from "vitest";
import { formatStat } from "./format";

describe("formatStat", () => {
  it("groups thousands, keeps one decimal on averages, and appends the unit", () => {
    expect(formatStat({ value: 0 })).toBe("0");
    expect(formatStat({ value: 12480, unit: "words" })).toBe("12,480 words");
    expect(formatStat({ value: 4.25, unit: "/ 5" })).toBe("4.3 / 5");
    expect(formatStat({ value: 4, unit: "/ 5" })).toBe("4 / 5");
  });
});
