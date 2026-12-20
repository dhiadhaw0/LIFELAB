import { describe, expect, it } from "vitest";
import { momentSchema } from "./schemas";

describe("momentSchema", () => {
  const ok = { title: "Moved to Lisbon", note: "", date: "2024-03-01" };
  it("needs a title", () => {
    expect(momentSchema.safeParse(ok).success).toBe(true);
    expect(momentSchema.safeParse({ ...ok, title: "   " }).success).toBe(false);
    expect(momentSchema.safeParse({ ...ok, title: "x".repeat(201) }).success).toBe(false);
  });
  it("limits the note and checks the date", () => {
    expect(momentSchema.safeParse({ ...ok, note: "n".repeat(2001) }).success).toBe(false);
    expect(momentSchema.safeParse({ ...ok, date: "" }).success).toBe(false);
    expect(momentSchema.safeParse({ ...ok, date: "01/03/2024" }).success).toBe(false);
  });
});
