import { monthLabel, plural } from "@/lib/format";

export type MonthCount = { month: string; count: number };

/** A count per month as plain CSS bars, with a text summary for assistive technology. */
export function MonthBars({ months, label, noun, verb = "completed", period = "in the last 12 months" }: { months: MonthCount[]; label: string; noun: string; verb?: string; period?: string }) {
  const max = Math.max(1, ...months.map((m) => m.count));
  const total = months.reduce((n, m) => n + m.count, 0);
  return (
    <figure aria-label={label}>
      <div className="flex h-24 items-end gap-1.5" aria-hidden>
        {months.map((m) => (
          <div key={m.month} className="flex h-full flex-1 flex-col justify-end" title={`${monthLabel(m.month)}: ${m.count}`}>
            <div
              className={`w-full rounded-t-md ${m.count ? "bg-terracotta" : "bg-sand"}`}
              style={{ height: m.count ? `${Math.max(8, (m.count / max) * 100)}%` : "4px" }}
            />
          </div>
        ))}
      </div>
      <div className="mt-1 flex gap-1.5 text-[10px] text-muted-foreground" aria-hidden>
        {months.map((m) => (
          <span key={m.month} className="flex-1 text-center">
            {monthLabel(m.month)}
          </span>
        ))}
      </div>
      <figcaption className="sr-only">
        {plural(total, noun)} {verb} {period}.{" "}
        {months
          .filter((m) => m.count > 0)
          .map((m) => `${monthLabel(m.month)}: ${m.count}`)
          .join(", ")}
      </figcaption>
    </figure>
  );
}
