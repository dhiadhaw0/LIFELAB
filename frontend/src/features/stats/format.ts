import type { Stat } from "./types";

/** "1,240" for a count; one decimal for an average ("4.2"). The unit, when there is one, follows. */
export function formatStat(s: Pick<Stat, "value" | "unit">): string {
  const n = Number.isInteger(s.value) ? s.value.toLocaleString("en") : s.value.toFixed(1);
  return s.unit ? `${n} ${s.unit}` : n;
}
