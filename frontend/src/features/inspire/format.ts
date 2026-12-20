export { formatDay, plural } from "@/lib/format";

/** A Date as "2026-03-01" in the browser's own calendar (never UTC, which can be another day). */
export function isoDay(d: Date): string {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}

/** The user's today. The server accepts it within a day of its own date. */
export function localToday(): string {
  return isoDay(new Date());
}

/** What to say about where a challenge stands today. Never a reproach: a missed day can always be caught up. */
export function standing(c: { status: string; totalDays: number; doneDays: number; todayNumber: number }): string {
  if (c.status === "COMPLETED") return "Every day done";
  if (c.status === "LET_GO") return "Let go for now";
  if (c.todayNumber < 1) return `Starts in ${1 - c.todayNumber} ${1 - c.todayNumber === 1 ? "day" : "days"}`;
  const reached = Math.min(c.todayNumber, c.totalDays);
  const behind = reached - c.doneDays;
  if (behind <= 0) return "You are up to date";
  return `${behind} ${behind === 1 ? "day" : "days"} to catch up on`;
}

function utc(iso: string): number {
  const [y, m, d] = iso.split("-").map(Number);
  return Date.UTC(y, m - 1, d);
}

/** Which day of a challenge a date is: 1 on the start date, 0 or less before it. */
export function dayNumber(startDate: string, today: string = localToday()): number {
  return Math.round((utc(today) - utc(startDate)) / 86_400_000) + 1;
}
