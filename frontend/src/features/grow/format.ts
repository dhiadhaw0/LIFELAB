import { formatDay } from "@/lib/format";

export { formatDay, plural } from "@/lib/format";

const pad = (n: number) => String(n).padStart(2, "0");

/** A Date as "2026-03-01" in the browser's own calendar (never UTC, which can be another day). */
export function isoDay(d: Date): string {
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

/** The user's today. The server accepts it within a day of its own date; "done today" belongs to the user's calendar. */
export function localToday(): string {
  return isoDay(new Date());
}

function parse(iso: string): Date {
  const [y, m, d] = iso.split("-").map(Number);
  return new Date(y, m - 1, d);
}

export function addDays(iso: string, days: number): string {
  const d = parse(iso);
  d.setDate(d.getDate() + days);
  return isoDay(d);
}

/** The Monday of the week that contains the day. */
export function mondayOf(iso: string): string {
  const d = parse(iso);
  d.setDate(d.getDate() - ((d.getDay() + 6) % 7));
  return isoDay(d);
}

const WEEKDAY = new Intl.DateTimeFormat("en", { weekday: "short" });
const WEEKDAY_NARROW = new Intl.DateTimeFormat("en", { weekday: "narrow" });
const SHORT = new Intl.DateTimeFormat("en", { day: "numeric", month: "short" });

export function weekdayShort(iso: string): string {
  return WEEKDAY.format(parse(iso));
}

export function weekdayNarrow(iso: string): string {
  return WEEKDAY_NARROW.format(parse(iso));
}

/** "Mar 2 to Mar 8". */
export function weekRange(start: string, end: string): string {
  return `${SHORT.format(parse(start))} to ${SHORT.format(parse(end))}`;
}

/** "Today", "Yesterday" or "Mar 1, 2026". */
export function relativeDay(iso: string, today: string): string {
  if (iso === today) return "Today";
  if (iso === addDays(today, -1)) return "Yesterday";
  return formatDay(iso);
}

/** The last `count` days ending on `today`, oldest first. */
export function lastDays(today: string, count: number): string[] {
  return Array.from({ length: count }, (_, i) => addDays(today, i - (count - 1)));
}

/** "3 of 5 days this week". */
export function weekProgress(count: number, target: number): string {
  return `${count} of ${target} ${target === 1 ? "day" : "days"} this week`;
}

/** "45 min", "1 h", "1 h 30 min". */
export function formatMinutes(minutes: number): string {
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  if (h === 0) return `${m} min`;
  return m === 0 ? `${h} h` : `${h} h ${m} min`;
}
