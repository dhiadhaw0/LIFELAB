import { describe, expect, it } from "vitest";
import { changePasswordSchema, profileSchema } from "./schemas";

const ok = { currentPassword: "old-password-1", newPassword: "new-password-2", confirmPassword: "new-password-2" };

describe("profileSchema", () => {
  it("trims the name and caps the bio", () => {
    expect(profileSchema.parse({ displayName: "  Ada  ", bio: "" }).displayName).toBe("Ada");
    expect(profileSchema.safeParse({ displayName: "A", bio: "" }).success).toBe(false);
    expect(profileSchema.safeParse({ displayName: "Ada", bio: "x".repeat(501) }).success).toBe(false);
    expect(profileSchema.safeParse({ displayName: "Ada", bio: "x".repeat(500) }).success).toBe(true);
  });
});

describe("changePasswordSchema", () => {
  it("accepts a valid change", () => {
    expect(changePasswordSchema.safeParse(ok).success).toBe(true);
  });

  it("requires a matching, different, policy-compliant new password", () => {
    expect(changePasswordSchema.safeParse({ ...ok, confirmPassword: "different-3" }).success).toBe(false);
    expect(changePasswordSchema.safeParse({ ...ok, newPassword: "old-password-1", confirmPassword: "old-password-1" }).success).toBe(false);
    expect(changePasswordSchema.safeParse({ ...ok, newPassword: "short1", confirmPassword: "short1" }).success).toBe(false);
    expect(changePasswordSchema.safeParse({ ...ok, currentPassword: "" }).success).toBe(false);
  });
});
