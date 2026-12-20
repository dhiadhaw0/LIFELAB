import { describe, expect, it } from "vitest";
import { blankToUndefined, bookSchema, intOrUndefined, linkSchema, listSchema, noteSchema } from "./schemas";

const book = { title: "Dune", author: "", category: "", totalPages: "", status: "PLANNED" as const, startedOn: "", finishedOn: "" };

describe("bookSchema", () => {
  it("accepts a title alone, with every optional field blank", () => {
    expect(bookSchema.safeParse(book).success).toBe(true);
  });

  it("requires a title that is not just spaces", () => {
    expect(bookSchema.safeParse({ ...book, title: "   " }).success).toBe(false);
  });

  it("accepts whole page counts in range and rejects the rest", () => {
    for (const ok of ["1", "412", "100000"]) expect(bookSchema.safeParse({ ...book, totalPages: ok }).success).toBe(true);
    for (const bad of ["0", "-3", "12.5", "abc", "100001"]) expect(bookSchema.safeParse({ ...book, totalPages: bad }).success).toBe(false);
  });

  it("refuses a finish date before the start date, and says which field", () => {
    const r = bookSchema.safeParse({ ...book, status: "COMPLETED", startedOn: "2026-05-10", finishedOn: "2026-05-01" });
    expect(r.success).toBe(false);
    expect(r.error?.issues[0].path).toEqual(["finishedOn"]);
    expect(bookSchema.safeParse({ ...book, startedOn: "2026-05-01", finishedOn: "2026-05-01" }).success).toBe(true);
  });

  it("rejects an unknown status", () => {
    expect(bookSchema.safeParse({ ...book, status: "FINISHED" }).success).toBe(false);
  });
});

describe("linkSchema", () => {
  const ok = (url: string) => linkSchema.safeParse({ url, title: "", note: "" }).success;

  it("accepts http and https addresses", () => {
    expect(ok("https://example.com/a?b=1#c")).toBe(true);
    expect(ok("  http://example.com  ")).toBe(true);
  });

  it("rejects anything that is not a plain web address", () => {
    for (const bad of [
      "",
      "javascript:alert(1)",
      "data:text/html,hi",
      "ftp://example.com/file",
      "file:///etc/passwd",
      "example.com",
      "/relative",
      "https://user:secret@example.com/",
    ]) {
      expect(ok(bad), bad).toBe(false);
    }
  });
});

describe("listSchema and noteSchema", () => {
  it("needs a list name", () => {
    expect(listSchema.safeParse({ name: " ", description: "" }).success).toBe(false);
    expect(listSchema.safeParse({ name: "Summer", description: "" }).success).toBe(true);
  });

  it("needs note text and accepts an optional page", () => {
    expect(noteSchema.safeParse({ type: "NOTE", content: "  ", page: "" }).success).toBe(false);
    expect(noteSchema.safeParse({ type: "QUOTE", content: "Fear is the mind-killer.", page: "12" }).success).toBe(true);
    expect(noteSchema.safeParse({ type: "QUOTE", content: "x", page: "0" }).success).toBe(false);
    expect(noteSchema.safeParse({ type: "OTHER", content: "x", page: "" }).success).toBe(false);
  });
});

describe("request helpers", () => {
  it("turns blanks into undefined so the field is omitted", () => {
    expect(blankToUndefined("  ")).toBeUndefined();
    expect(blankToUndefined(" a ")).toBe("a");
    expect(intOrUndefined("")).toBeUndefined();
    expect(intOrUndefined(" 42 ")).toBe(42);
  });
});
