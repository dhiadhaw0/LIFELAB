import { describe, expect, it } from "vitest";
import { blankToUndefined, goalSchema, habitSchema, journalSchema, milestoneSchema, minutesOrUndefined, moodSchema, objectiveSchema } from "./schemas";

describe("goalSchema", () => {
  it("needs a title", () => {
    expect(goalSchema.safeParse({ title: "  ", description: "", category: "", targetDate: "" }).success).toBe(false);
    expect(goalSchema.safeParse({ title: "Run 5k", description: "", category: "", targetDate: "" }).success).toBe(true);
  });
  it("accepts an empty or ISO target date only", () => {
    const base = { title: "x", description: "", category: "" };
    expect(goalSchema.safeParse({ ...base, targetDate: "2026-12-31" }).success).toBe(true);
    expect(goalSchema.safeParse({ ...base, targetDate: "31/12/2026" }).success).toBe(false);
  });
});

describe("small schemas", () => {
  it("require a step and an objective title", () => {
    expect(milestoneSchema.safeParse({ title: "" }).success).toBe(false);
    expect(objectiveSchema.safeParse({ title: "Call mum" }).success).toBe(true);
  });
  it("keeps habit targets between 1 and 7 days", () => {
    const base = { name: "Stretch", description: "" };
    expect(habitSchema.safeParse({ ...base, targetPerWeek: 0 }).success).toBe(false);
    expect(habitSchema.safeParse({ ...base, targetPerWeek: 8 }).success).toBe(false);
    expect(habitSchema.safeParse({ ...base, targetPerWeek: 7 }).success).toBe(true);
  });
});

describe("journalSchema", () => {
  const ok = { kind: "GRATITUDE", title: "", content: "Sunny walk", entryDate: "2026-03-01", minutes: "" };
  it("needs some content", () => {
    expect(journalSchema.safeParse(ok).success).toBe(true);
    expect(journalSchema.safeParse({ ...ok, content: "   " }).success).toBe(false);
  });
  it("checks minutes when given", () => {
    expect(journalSchema.safeParse({ ...ok, minutes: "45" }).success).toBe(true);
    expect(journalSchema.safeParse({ ...ok, minutes: "0" }).success).toBe(false);
    expect(journalSchema.safeParse({ ...ok, minutes: "1441" }).success).toBe(false);
    expect(journalSchema.safeParse({ ...ok, minutes: "abc" }).success).toBe(false);
  });
});

describe("moodSchema", () => {
  it("needs a mood from 1 to 5, energy and note are optional", () => {
    expect(moodSchema.safeParse({ mood: 3, note: "" }).success).toBe(true);
    expect(moodSchema.safeParse({ mood: 0, note: "" }).success).toBe(false);
    expect(moodSchema.safeParse({ mood: 6, note: "" }).success).toBe(false);
    expect(moodSchema.safeParse({ mood: 4, energy: 6, note: "" }).success).toBe(false);
  });
});

describe("helpers", () => {
  it("turn blanks into undefined", () => {
    expect(blankToUndefined("  ")).toBeUndefined();
    expect(blankToUndefined(" hi ")).toBe("hi");
    expect(minutesOrUndefined("")).toBeUndefined();
    expect(minutesOrUndefined(" 30 ")).toBe(30);
  });
});
