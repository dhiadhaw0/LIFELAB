import { describe, expect, it } from "vitest";
import { commentSchema, reportSchema } from "./schemas";

describe("commentSchema", () => {
  it("trims, and refuses empty or over-long comments", () => {
    expect(commentSchema.parse({ body: "  Lovely.  " }).body).toBe("Lovely.");
    expect(commentSchema.safeParse({ body: "   " }).success).toBe(false);
    expect(commentSchema.safeParse({ body: "x".repeat(1000) }).success).toBe(true);
    expect(commentSchema.safeParse({ body: "x".repeat(1001) }).success).toBe(false);
  });
});

describe("reportSchema", () => {
  it("needs a known reason and keeps the details short", () => {
    expect(reportSchema.safeParse({ reason: "SPAM", details: "" }).success).toBe(true);
    expect(reportSchema.safeParse({ reason: "BORED", details: "" }).success).toBe(false);
    expect(reportSchema.safeParse({ reason: "OTHER", details: "d".repeat(501) }).success).toBe(false);
  });
});
