import { describe, expect, it } from "vitest";
import { dayNumber, isoDay, standing } from "./format";

describe("dayNumber", () => {
  it("counts the start date as day 1", () => {
    expect(dayNumber("2026-03-01", "2026-03-01")).toBe(1);
    expect(dayNumber("2026-03-01", "2026-03-04")).toBe(4);
  });

  it("is 0 or less before the start", () => {
    expect(dayNumber("2026-03-10", "2026-03-09")).toBe(0);
    expect(dayNumber("2026-03-10", "2026-03-05")).toBe(-4);
  });

  it("is not thrown by a daylight saving change", () => {
    expect(dayNumber("2026-03-28", "2026-03-30")).toBe(3);
    expect(dayNumber("2026-10-24", "2026-10-26")).toBe(3);
  });
});

describe("isoDay", () => {
  it("uses the calendar day of the browser, zero padded", () => {
    expect(isoDay(new Date(2026, 0, 5))).toBe("2026-01-05");
  });
});

describe("standing", () => {
  const base = { status: "ACTIVE", totalDays: 7, doneDays: 0, todayNumber: 1 };

  it("says when a challenge has not started", () => {
    expect(standing({ ...base, todayNumber: 0 })).toBe("Starts in 1 day");
    expect(standing({ ...base, todayNumber: -2 })).toBe("Starts in 3 days");
  });

  it("is up to date when every day that has come is done", () => {
    expect(standing({ ...base, doneDays: 0, todayNumber: 1 })).toBe("1 day to catch up on");
    expect(standing({ ...base, doneDays: 3, todayNumber: 3 })).toBe("You are up to date");
  });

  it("offers catching up, never reproach", () => {
    expect(standing({ ...base, doneDays: 1, todayNumber: 4 })).toBe("3 days to catch up on");
    expect(standing({ ...base, doneDays: 3, todayNumber: 4 })).toBe("1 day to catch up on");
  });

  it("does not count days past the end", () => {
    expect(standing({ ...base, doneDays: 5, todayNumber: 20 })).toBe("2 days to catch up on");
  });

  it("names finished and let-go challenges", () => {
    expect(standing({ ...base, status: "COMPLETED", doneDays: 7 })).toBe("Every day done");
    expect(standing({ ...base, status: "LET_GO" })).toBe("Let go for now");
  });
});
