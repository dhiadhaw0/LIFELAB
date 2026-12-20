import { describe, expect, it } from "vitest";
import { blankToUndefined, materialSchema, moneyOrUndefined, projectSchema, stepSchema } from "./schemas";

const project = {
  title: "Oak shelf",
  description: "",
  category: "",
  status: "PLANNED" as const,
  difficulty: "" as const,
  startDate: "",
  targetDate: "",
  completedOn: "",
  estimatedBudget: "",
  budgetCurrency: "EUR",
};

describe("projectSchema", () => {
  it("accepts a title alone, with every optional field blank", () => {
    expect(projectSchema.safeParse(project).success).toBe(true);
  });

  it("requires a title that is not just spaces", () => {
    expect(projectSchema.safeParse({ ...project, title: "   " }).success).toBe(false);
  });

  it("accepts amounts with a point or a comma and rejects the rest", () => {
    for (const ok of ["0", "25", "24.5", "24,50", "99999999.99"]) {
      expect(projectSchema.safeParse({ ...project, estimatedBudget: ok }).success, ok).toBe(true);
    }
    for (const bad of ["-1", "12.345", "abc", "1e3", "100000000"]) {
      expect(projectSchema.safeParse({ ...project, estimatedBudget: bad }).success, bad).toBe(false);
    }
  });

  it("wants a three-letter currency code", () => {
    expect(projectSchema.safeParse({ ...project, budgetCurrency: "usd" }).success).toBe(true);
    expect(projectSchema.safeParse({ ...project, budgetCurrency: "EURO" }).success).toBe(false);
    expect(projectSchema.safeParse({ ...project, budgetCurrency: "" }).success).toBe(false);
  });

  it("refuses an expected date before the start date, and says which field", () => {
    const r = projectSchema.safeParse({ ...project, startDate: "2026-05-10", targetDate: "2026-05-01" });
    expect(r.success).toBe(false);
    expect(r.error?.issues[0].path).toEqual(["targetDate"]);
    expect(projectSchema.safeParse({ ...project, startDate: "2026-05-01", targetDate: "2026-05-01" }).success).toBe(true);
  });

  it("refuses a completion date before the start date", () => {
    const r = projectSchema.safeParse({ ...project, status: "COMPLETED", startDate: "2026-05-10", completedOn: "2026-05-01" });
    expect(r.success).toBe(false);
    expect(r.error?.issues[0].path).toEqual(["completedOn"]);
  });

  it("rejects an unknown status or difficulty", () => {
    expect(projectSchema.safeParse({ ...project, status: "DONE" }).success).toBe(false);
    expect(projectSchema.safeParse({ ...project, difficulty: "EXPERT" }).success).toBe(false);
  });
});

describe("stepSchema and materialSchema", () => {
  it("need a name", () => {
    expect(stepSchema.safeParse({ title: " ", description: "" }).success).toBe(false);
    expect(stepSchema.safeParse({ title: "Sand", description: "" }).success).toBe(true);
    expect(materialSchema.safeParse({ kind: "TOOL", name: "", quantity: "", cost: "" }).success).toBe(false);
    expect(materialSchema.safeParse({ kind: "TOOL", name: "Saw", quantity: "", cost: "12,5" }).success).toBe(true);
    expect(materialSchema.safeParse({ kind: "WIDGET", name: "Saw", quantity: "", cost: "" }).success).toBe(false);
  });
});

describe("helpers", () => {
  it("turn blanks into undefined and read both decimal separators", () => {
    expect(blankToUndefined("  ")).toBeUndefined();
    expect(blankToUndefined(" x ")).toBe("x");
    expect(moneyOrUndefined("")).toBeUndefined();
    expect(moneyOrUndefined("24,50")).toBe(24.5);
    expect(moneyOrUndefined("24.5")).toBe(24.5);
    expect(moneyOrUndefined("0")).toBe(0);
  });
});
