export { formatDay, monthLabel, plural } from "@/lib/format";

/** "120 of 300 pages" or "page 120" when the length is unknown. */
export function pageProgress(currentPage: number, totalPages?: number): string {
  if (totalPages) return `${currentPage.toLocaleString("en")} of ${totalPages.toLocaleString("en")} pages`;
  return currentPage > 0 ? `Page ${currentPage.toLocaleString("en")}` : "Not started";
}
