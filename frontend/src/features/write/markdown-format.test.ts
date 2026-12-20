import { describe, expect, it } from "vitest";
import { applyFormat } from "./markdown-format";

describe("applyFormat", () => {
  it("wraps a selection and keeps it selected", () => {
    const r = applyFormat("hello world", 6, 11, "bold");
    expect(r.text).toBe("hello **world**");
    expect(r.text.slice(r.selectionStart, r.selectionEnd)).toBe("world");
  });

  it("inserts a placeholder when nothing is selected", () => {
    const r = applyFormat("a b", 1, 1, "italic");
    expect(r.text).toBe("a_italic text_ b");
    expect(r.text.slice(r.selectionStart, r.selectionEnd)).toBe("italic text");
  });

  it("toggles formatting off when the selection is already wrapped", () => {
    const r = applyFormat("hello **world**", 8, 13, "bold");
    expect(r.text).toBe("hello world");
    expect(r.text.slice(r.selectionStart, r.selectionEnd)).toBe("world");
  });

  it("builds a link and selects the url part", () => {
    const r = applyFormat("see docs", 4, 8, "link");
    expect(r.text).toBe("see [docs](https://)");
    expect(r.text.slice(r.selectionStart, r.selectionEnd)).toBe("https://");
  });

  it("prefixes every touched line for headings, quotes and bullets, and toggles them off", () => {
    expect(applyFormat("one\ntwo\nthree", 0, 7, "bullet").text).toBe("- one\n- two\nthree");
    expect(applyFormat("- one\n- two\nthree", 0, 11, "bullet").text).toBe("one\ntwo\nthree");
    expect(applyFormat("title", 2, 2, "heading").text).toBe("## title");
    expect(applyFormat("a\nb", 0, 3, "quote").text).toBe("> a\n> b");
  });

  it("numbers lines in order and does not duplicate numbering", () => {
    expect(applyFormat("a\nb\nc", 0, 5, "numbered").text).toBe("1. a\n2. b\n3. c");
    expect(applyFormat("1. a\n2. b", 0, 9, "numbered").text).toBe("a\nb");
  });

  it("formats only the line the cursor is on", () => {
    const r = applyFormat("keep\nchange me\nkeep", 7, 7, "heading");
    expect(r.text).toBe("keep\n## change me\nkeep");
  });
});
