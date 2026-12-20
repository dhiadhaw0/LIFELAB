const DAY = new Intl.DateTimeFormat("en", { day: "numeric", month: "short", year: "numeric" });
const MONTH = new Intl.DateTimeFormat("en", { month: "short" });

/** Formats a date-only value such as "2026-03-01" without a timezone shift (new Date("2026-03-01") is UTC midnight). */
export function formatDay(iso: string): string {
  const [y, m, d] = iso.split("-").map(Number);
  return DAY.format(new Date(y, m - 1, d));
}

/** "2026-03" → "Mar". */
export function monthLabel(yearMonth: string): string {
  const [y, m] = yearMonth.split("-").map(Number);
  return MONTH.format(new Date(y, m - 1, 1));
}

export function plural(n: number, one: string, many = `${one}s`): string {
  return `${n.toLocaleString("en")} ${n === 1 ? one : many}`;
}

/** "120 of 300 pages" or "page 120" when the length is unknown. */
export function pageProgress(currentPage: number, totalPages?: number): string {
  if (totalPages) return `${currentPage.toLocaleString("en")} of ${totalPages.toLocaleString("en")} pages`;
  return currentPage > 0 ? `Page ${currentPage.toLocaleString("en")}` : "Not started";
}
