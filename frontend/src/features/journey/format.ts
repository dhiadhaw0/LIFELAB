export { formatDay, plural } from "@/lib/format";

const MONTH_TITLE = new Intl.DateTimeFormat("en", { month: "long", year: "numeric" });
const MONTH_NAME = new Intl.DateTimeFormat("en", { month: "long" });

/** "2026-03" or "2026-03-14" → "March 2026". */
export function monthTitle(isoOrMonth: string): string {
  const [y, m] = isoOrMonth.split("-").map(Number);
  return MONTH_TITLE.format(new Date(y, m - 1, 1));
}

/** 1 → "January". */
export function monthName(month: number): string {
  return MONTH_NAME.format(new Date(2000, month - 1, 1));
}

export function currentYear(): number {
  return new Date().getFullYear();
}

/** The user's own calendar day, as "2026-03-01" (never UTC, which can be another day). */
export function localToday(): string {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}

export function yearRange(year: number): { from: string; to: string } {
  return { from: `${year}-01-01`, to: `${year}-12-31` };
}

/** Moments grouped under their month, keeping the order they came in. */
export function groupByMonth<T extends { date: string }>(items: T[]): { month: string; items: T[] }[] {
  const groups: { month: string; items: T[] }[] = [];
  for (const item of items) {
    const month = item.date.slice(0, 7);
    const last = groups[groups.length - 1];
    if (last && last.month === month) last.items.push(item);
    else groups.push({ month, items: [item] });
  }
  return groups;
}
