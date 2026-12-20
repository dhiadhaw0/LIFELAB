import { describe, expect, it } from "vitest";
import { challengeSchema, ideaSchema } from "./schemas";

describe("ideaSchema", () => {
  it("needs a title", () => {
    expect(ideaSchema.safeParse({ title: "   ", note: "", area: "" }).success).toBe(false);
    expect(ideaSchema.safeParse({ title: "A lighthouse story", note: "", area: "WRITE" }).success).toBe(true);
  });

  it("limits the title and the note", () => {
    expect(ideaSchema.safeParse({ title: "x".repeat(201), note: "", area: "" }).success).toBe(false);
    expect(ideaSchema.safeParse({ title: "ok", note: "n".repeat(5001), area: "" }).success).toBe(false);
  });

  it("only accepts a known area", () => {
    expect(ideaSchema.safeParse({ title: "ok", note: "", area: "NOWHERE" }).success).toBe(false);
  });
});

describe("challengeSchema", () => {
  const ok = { title: "Sketch", description: "", area: "", totalDays: "7" };

  it("accepts 3 to 60 days", () => {
    expect(challengeSchema.safeParse({ ...ok, totalDays: "3" }).success).toBe(true);
    expect(challengeSchema.safeParse({ ...ok, totalDays: "60" }).success).toBe(true);
    expect(challengeSchema.safeParse({ ...ok, totalDays: "2" }).success).toBe(false);
    expect(challengeSchema.safeParse({ ...ok, totalDays: "61" }).success).toBe(false);
    expect(challengeSchema.safeParse({ ...ok, totalDays: "seven" }).success).toBe(false);
    expect(challengeSchema.safeParse({ ...ok, totalDays: "" }).success).toBe(false);
  });

  it("needs a title", () => {
    expect(challengeSchema.safeParse({ ...ok, title: " " }).success).toBe(false);
  });
});
