import { describe, expect, it } from "vitest";
import { isPublicPath, safeNextPath } from "./navigation";

describe("safeNextPath", () => {
  it("allows same-site relative paths", () => {
    expect(safeNextPath("/write")).toBe("/write");
    expect(safeNextPath("/read?x=1")).toBe("/read?x=1");
  });

  it.each(["https://evil.example", "//evil.example", "/\\evil.example", "javascript:alert(1)", "write", "", null, undefined])(
    "falls back for %s (open-redirect protection)",
    (value) => {
      expect(safeNextPath(value as string | null | undefined)).toBe("/dashboard");
    },
  );
});

describe("isPublicPath", () => {
  it("recognises landing and auth pages only", () => {
    for (const p of ["/", "/login", "/register", "/reset-password", "/verify-email", "/forgot-password"]) {
      expect(isPublicPath(p)).toBe(true);
    }
    for (const p of ["/dashboard", "/write", "/settings", "/loginx"]) expect(isPublicPath(p)).toBe(false);
  });
});
