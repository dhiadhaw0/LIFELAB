export { formatDay, monthLabel, plural } from "@/lib/format";

/** "€24.50", or "USD 24.50"-style output from Intl for any ISO currency; falls back to a plain number if the code is unknown. */
export function formatMoney(amount: number, currency: string): string {
  try {
    return new Intl.NumberFormat("en", { style: "currency", currency }).format(amount);
  } catch {
    return `${amount.toFixed(2)} ${currency}`;
  }
}

/** "3 of 8 steps done" or "No steps yet". */
export function stepProgress(done: number, total: number): string {
  if (total === 0) return "No steps yet";
  return `${done} of ${total} ${total === 1 ? "step" : "steps"} done`;
}

/** The new id order after moving `index` one place up (-1) or down (+1); unchanged at the ends. */
export function move(ids: string[], index: number, by: -1 | 1): string[] {
  const to = index + by;
  if (to < 0 || to >= ids.length) return ids;
  const next = [...ids];
  [next[index], next[to]] = [next[to], next[index]];
  return next;
}
