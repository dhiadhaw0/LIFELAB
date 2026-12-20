import { describe, expect, it } from "vitest";
import { formatMoney, move, stepProgress } from "./format";

describe("formatMoney", () => {
  it("formats in the project's currency", () => {
    expect(formatMoney(24.5, "EUR")).toBe("€24.50");
    expect(formatMoney(1200, "USD")).toBe("$1,200.00");
  });

  it("falls back to a plain amount for an unknown currency code", () => {
    expect(formatMoney(5, "XXXX")).toBe("5.00 XXXX");
  });
});

describe("stepProgress", () => {
  it("describes the steps in words", () => {
    expect(stepProgress(0, 0)).toBe("No steps yet");
    expect(stepProgress(1, 1)).toBe("1 of 1 step done");
    expect(stepProgress(3, 8)).toBe("3 of 8 steps done");
  });
});

describe("move", () => {
  it("swaps a step with its neighbour and stops at the ends", () => {
    expect(move(["a", "b", "c"], 1, -1)).toEqual(["b", "a", "c"]);
    expect(move(["a", "b", "c"], 1, 1)).toEqual(["a", "c", "b"]);
    expect(move(["a", "b", "c"], 0, -1)).toEqual(["a", "b", "c"]);
    expect(move(["a", "b", "c"], 2, 1)).toEqual(["a", "b", "c"]);
  });

  it("does not modify the list it was given", () => {
    const ids = ["a", "b"];
    move(ids, 0, 1);
    expect(ids).toEqual(["a", "b"]);
  });
});
