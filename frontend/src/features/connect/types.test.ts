import { describe, expect, it } from "vitest";
import { contentHref, profileHref } from "./types";

describe("links", () => {
  it("sends articles and experiences to their public pages and people to their profile", () => {
    expect(contentHref("ARTICLE", "a1")).toBe("/p/a1");
    expect(contentHref("EXPERIENCE", "e1")).toBe("/x/e1");
    expect(profileHref("u1")).toBe("/u/u1");
  });
});
