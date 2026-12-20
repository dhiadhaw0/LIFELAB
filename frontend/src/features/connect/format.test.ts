import { describe, expect, it } from "vitest";
import { actorName, memberSince, notificationAction, timeAgo } from "./format";

const NOW = new Date("2026-06-15T12:00:00Z").getTime();
const ago = (ms: number) => new Date(NOW - ms).toISOString();
const MIN = 60_000;
const HOUR = 60 * MIN;
const DAY = 24 * HOUR;

describe("timeAgo", () => {
  it("says how long ago in the most natural unit", () => {
    expect(timeAgo(ago(20_000), NOW)).toBe("just now");
    expect(timeAgo(ago(5 * MIN), NOW)).toBe("5 min ago");
    expect(timeAgo(ago(3 * HOUR), NOW)).toBe("3 h ago");
    expect(timeAgo(ago(DAY + HOUR), NOW)).toBe("yesterday");
    expect(timeAgo(ago(3 * DAY), NOW)).toBe("3 days ago");
  });

  it("falls back to a date after a week, and never goes negative for a clock that is slightly ahead", () => {
    expect(timeAgo(ago(30 * DAY), NOW)).toMatch(/2026/);
    expect(timeAgo(new Date(NOW + 5 * MIN).toISOString(), NOW)).toBe("just now");
  });
});

describe("notifications", () => {
  it("describes each kind of event", () => {
    expect(notificationAction({ type: "FOLLOWED" })).toBe("started following you");
    expect(notificationAction({ type: "LIKED", title: "On engines" })).toBe("liked “On engines”");
    expect(notificationAction({ type: "COMMENTED", title: "On engines" })).toBe("commented on “On engines”");
    expect(notificationAction({ type: "LIKED" })).toBe("liked your work");
  });

  it("names someone whose account is gone", () => {
    expect(actorName({})).toBe("Someone");
    expect(actorName({ actor: { id: "1", displayName: "Ada", profilePublic: true } })).toBe("Ada");
  });
});

describe("memberSince", () => {
  it("shows month and year", () => {
    expect(memberSince("2026-03-10T10:00:00Z")).toBe("March 2026");
  });
});
