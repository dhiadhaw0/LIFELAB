import { describe, expect, it } from "vitest";
import { AVATAR_MAX_BYTES, validateAvatarFile } from "./avatar-file";

describe("validateAvatarFile", () => {
  it("accepts JPEG and PNG within the limit", () => {
    expect(validateAvatarFile({ type: "image/png", size: 1000 })).toBeNull();
    expect(validateAvatarFile({ type: "image/jpeg", size: AVATAR_MAX_BYTES })).toBeNull();
  });

  it("rejects other types, even images", () => {
    expect(validateAvatarFile({ type: "image/gif", size: 10 })).toMatch(/JPEG or PNG/);
    expect(validateAvatarFile({ type: "image/svg+xml", size: 10 })).toMatch(/JPEG or PNG/);
    expect(validateAvatarFile({ type: "", size: 10 })).toMatch(/JPEG or PNG/);
  });

  it("rejects empty and oversized files", () => {
    expect(validateAvatarFile({ type: "image/png", size: 0 })).toMatch(/empty/);
    expect(validateAvatarFile({ type: "image/png", size: AVATAR_MAX_BYTES + 1 })).toMatch(/5 MB/);
  });
});
