import { describe, expect, it } from "vitest";
import { highlight } from "./highlight";

describe("highlight", () => {
  it("marks every word wherever it is, ignoring case", () => {
    expect(highlight("Lisbon trip to Porto", "TRIP lisbon")).toEqual([
      { text: "Lisbon", match: true },
      { text: " ", match: false },
      { text: "trip", match: true },
      { text: " to Porto", match: false },
    ]);
  });

  it("treats the query as text, not as a pattern", () => {
    expect(highlight("a (b) c.d", "(b) .")).toEqual([
      { text: "a ", match: false },
      { text: "(b)", match: true },
      { text: " c", match: false },
      { text: ".", match: true },
      { text: "d", match: false },
    ]);
    expect(() => highlight("x", "[")).not.toThrow();
  });

  it("returns the text untouched when there is nothing to mark", () => {
    expect(highlight("hello", "  ")).toEqual([{ text: "hello", match: false }]);
    expect(highlight("hello", "zzz")).toEqual([{ text: "hello", match: false }]);
  });

  it("never turns markup into anything but text", () => {
    expect(highlight("<b>bold</b>", "bold")).toEqual([
      { text: "<b>", match: false },
      { text: "bold", match: true },
      { text: "</b>", match: false },
    ]);
  });
});
