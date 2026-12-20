import { describe, expect, it } from "vitest";
import { loginSchema, passwordSchema, registerSchema, resetPasswordSchema } from "./schemas";

describe("passwordSchema (mirrors the backend policy)", () => {
  it.each(["correct-horse-9", "Tr0ub4dor&3xyz", "mot de passe long 1", "pässwörd-123456"])("accepts %s", (p) => {
    expect(passwordSchema.safeParse(p).success).toBe(true);
  });

  it.each(["short1!", "onlyletterslong", "1234567890123", "letters and spaces only"])("rejects %s", (p) => {
    expect(passwordSchema.safeParse(p).success).toBe(false);
  });

  it("rejects passwords BCrypt would truncate (over 72 bytes) and accepts exactly 72", () => {
    expect(passwordSchema.safeParse("a1".repeat(37)).success).toBe(false);
    expect(passwordSchema.safeParse("a1".repeat(36)).success).toBe(true);
  });
});

describe("registerSchema", () => {
  const valid = { displayName: "Ada", email: "ada@example.com", password: "correct-horse-9", confirmPassword: "correct-horse-9" };

  it("accepts valid input and trims the e-mail", () => {
    const r = registerSchema.safeParse({ ...valid, email: "  ada@example.com " });
    expect(r.success).toBe(true);
    expect(r.data?.email).toBe("ada@example.com");
  });

  it("reports mismatched confirmation on the confirm field", () => {
    const r = registerSchema.safeParse({ ...valid, confirmPassword: "different-1234" });
    expect(r.success).toBe(false);
    expect(r.error?.issues[0].path).toEqual(["confirmPassword"]);
  });

  it("rejects bad e-mail and too-short names", () => {
    const r = registerSchema.safeParse({ ...valid, email: "nope", displayName: "A" });
    expect(r.error?.issues.map((i) => i.path[0])).toEqual(expect.arrayContaining(["email", "displayName"]));
  });
});

describe("loginSchema / resetPasswordSchema", () => {
  it("requires both login fields", () => {
    expect(loginSchema.safeParse({ email: "", password: "" }).success).toBe(false);
    expect(loginSchema.safeParse({ email: "a@b.co", password: "x" }).success).toBe(true);
  });

  it("applies the same policy and confirmation to resets", () => {
    expect(resetPasswordSchema.safeParse({ newPassword: "weak", confirmPassword: "weak" }).success).toBe(false);
    expect(resetPasswordSchema.safeParse({ newPassword: "correct-horse-9", confirmPassword: "nope" }).success).toBe(false);
    expect(resetPasswordSchema.safeParse({ newPassword: "correct-horse-9", confirmPassword: "correct-horse-9" }).success).toBe(true);
  });
});
