import { describe, expect, it } from "vitest";
import { blankToUndefined, coordinateOrUndefined, experienceSchema } from "./schemas";

const experience = {
  title: "Lisbon",
  kind: "PLACE" as const,
  status: "WISHLIST" as const,
  description: "",
  tips: "",
  location: "",
  category: "",
  latitude: "",
  longitude: "",
  startDate: "",
  endDate: "",
};

describe("experienceSchema", () => {
  it("accepts a title alone, with every optional field blank", () => {
    expect(experienceSchema.safeParse(experience).success).toBe(true);
  });

  it("requires a title that is not just spaces", () => {
    expect(experienceSchema.safeParse({ ...experience, title: "   " }).success).toBe(false);
  });

  it("accepts coordinates with a point or a comma within range, and rejects the rest", () => {
    for (const [lat, lon] of [["0", "0"], ["38.7223", "-9.1393"], ["-90", "180"], ["48,8566", "2,3522"]]) {
      expect(experienceSchema.safeParse({ ...experience, latitude: lat, longitude: lon }).success, `${lat} ${lon}`).toBe(true);
    }
    for (const [lat, lon] of [["91", "0"], ["0", "181"], ["abc", "0"], ["1.1234567", "0"]]) {
      expect(experienceSchema.safeParse({ ...experience, latitude: lat, longitude: lon }).success, `${lat} ${lon}`).toBe(false);
    }
  });

  it("wants both coordinates or neither, naming the field to fix", () => {
    const result = experienceSchema.safeParse({ ...experience, latitude: "38.7" });
    expect(result.success).toBe(false);
    if (!result.success) expect(result.error.issues[0].path).toEqual(["longitude"]);
    expect(experienceSchema.safeParse({ ...experience, longitude: "-9.1" }).success).toBe(false);
  });

  it("refuses an end date without a start, or before it", () => {
    expect(experienceSchema.safeParse({ ...experience, endDate: "2026-05-02" }).success).toBe(false);
    expect(experienceSchema.safeParse({ ...experience, startDate: "2026-05-03", endDate: "2026-05-02" }).success).toBe(false);
    expect(experienceSchema.safeParse({ ...experience, startDate: "2026-05-02", endDate: "2026-05-02" }).success).toBe(true);
    expect(experienceSchema.safeParse({ ...experience, startDate: "2026-05-02" }).success).toBe(true);
  });

  it("limits the length of the free texts", () => {
    expect(experienceSchema.safeParse({ ...experience, title: "x".repeat(201) }).success).toBe(false);
    expect(experienceSchema.safeParse({ ...experience, tips: "x".repeat(5_001) }).success).toBe(false);
    expect(experienceSchema.safeParse({ ...experience, description: "x".repeat(20_001) }).success).toBe(false);
  });
});

describe("converters", () => {
  it("turns blank text into undefined and trims the rest", () => {
    expect(blankToUndefined("  ")).toBeUndefined();
    expect(blankToUndefined(undefined)).toBeUndefined();
    expect(blankToUndefined(" Alfama ")).toBe("Alfama");
  });

  it("reads coordinates typed with a comma", () => {
    expect(coordinateOrUndefined("48,8566")).toBe(48.8566);
    expect(coordinateOrUndefined("-9.1393")).toBe(-9.1393);
    expect(coordinateOrUndefined("")).toBeUndefined();
  });
});
