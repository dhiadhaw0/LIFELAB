"use client";

import { ChevronLeft, ChevronRight, Sparkles } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { MonthBars } from "@/components/common/month-bars";
import { PageHeader } from "@/components/common/page-header";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { currentYear, formatDay, monthName, plural } from "../format";
import { useRecap } from "../hooks";
import { MOMENT_KIND_LABEL, momentHref } from "../types";
import { MomentIcon } from "./moment-icon";

const MONTHS = Array.from({ length: 12 }, (_, i) => i + 1);

function Stat({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="rounded-2xl bg-card px-4 py-3 shadow-soft ring-1 ring-border">
      <p className="font-heading text-3xl font-semibold tabular-nums">{value}</p>
      <p className="text-xs text-muted-foreground">{label}</p>
    </div>
  );
}

/** A look back at a month or a year: what happened, by kind and by month, and the moments worth remembering. */
export function RecapPage() {
  const thisYear = currentYear();
  const [year, setYear] = useState(thisYear);
  const [month, setMonth] = useState<number | undefined>(undefined);
  const recap = useRecap(year, month);
  const data = recap.data;
  const period = month ? `${monthName(month)} ${year}` : String(year);

  return (
    <>
      <PageHeader
        eyebrow="My Life Journey"
        title="Recap"
        description="A look back at a month or a whole year. Only what you did is counted, never what you did not."
      />

      <div className="mb-8 flex flex-wrap items-end gap-4">
        <div className="flex items-center gap-1" role="group" aria-label="Year">
          <Button type="button" variant="ghost" size="sm" aria-label="Previous year" onClick={() => setYear((y) => y - 1)}>
            <ChevronLeft aria-hidden />
          </Button>
          <span className="min-w-16 text-center font-heading text-2xl font-semibold tabular-nums" aria-live="polite">
            {year}
          </span>
          <Button type="button" variant="ghost" size="sm" aria-label="Next year" disabled={year >= thisYear} onClick={() => setYear((y) => y + 1)}>
            <ChevronRight aria-hidden />
          </Button>
        </div>
        <div className="space-y-1.5">
          <Label htmlFor="recap-month">Month</Label>
          <select
            id="recap-month"
            value={month ?? ""}
            onChange={(e) => setMonth(e.target.value === "" ? undefined : Number(e.target.value))}
            className="h-10 rounded-lg border border-input bg-transparent px-2.5 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
          >
            <option value="">Whole year</option>
            {MONTHS.map((m) => (
              <option key={m} value={m}>
                {monthName(m)}
              </option>
            ))}
          </select>
        </div>
      </div>

      {recap.isPending && <Skeleton className="h-48 rounded-3xl" aria-busy="true" aria-label="Loading your recap" />}
      {recap.isError && <FormAlert>Could not load your recap. Please try again.</FormAlert>}

      {data && (
        <div className={recap.isPlaceholderData ? "space-y-8 opacity-60 transition-opacity" : "space-y-8 transition-opacity"}>
          <section aria-label={`Recap of ${period}`} className="space-y-5">
            <h2 className="font-heading text-2xl font-semibold">{period}</h2>
            {data.total === 0 ? (
              <EmptyState
                icon={<Sparkles />}
                title="A quiet stretch"
                description="Nothing was marked on your timeline in this period. Quiet times count too."
              />
            ) : (
              <>
                <div className="grid grid-cols-2 gap-3 sm:max-w-md">
                  <Stat label={data.total === 1 ? "moment" : "moments"} value={data.total} />
                  <Stat label={data.activeDays === 1 ? "day with a moment" : "days with a moment"} value={data.activeDays} />
                </div>
                <ul aria-label="By kind" className="flex flex-wrap gap-2">
                  {data.byKind
                    .filter((k) => k.count > 0)
                    .map((k) => (
                      <li key={k.kind} className="flex items-center gap-2 rounded-full bg-card py-1 pr-4 pl-1 text-sm shadow-soft ring-1 ring-border">
                        <MomentIcon kind={k.kind} className="size-7" />
                        <span>
                          {k.count} · {MOMENT_KIND_LABEL[k.kind]}
                        </span>
                      </li>
                    ))}
                </ul>
              </>
            )}
          </section>

          <section aria-label="Month by month" className="space-y-3 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
            <h2 className="font-heading text-xl font-semibold">Month by month in {data.year}</h2>
            <MonthBars months={data.months} label={`Moments per month in ${data.year}`} noun="moment" verb="marked" period={`in ${data.year}`} />
          </section>

          {data.highlights.length > 0 && (
            <section aria-label="Highlights" className="space-y-3">
              <h2 className="font-heading text-2xl font-semibold">Worth remembering</h2>
              <ul className="space-y-3">
                {data.highlights.map((m) => {
                  const href = momentHref(m);
                  return (
                    <li key={`${m.kind}-${m.id}`} className="flex gap-4 rounded-3xl bg-card p-4 shadow-soft ring-1 ring-border">
                      <MomentIcon kind={m.kind} />
                      <div className="min-w-0">
                        <p className="text-xs text-muted-foreground">
                          <span className="font-medium text-terracotta">{MOMENT_KIND_LABEL[m.kind]}</span> · {formatDay(m.date)}
                        </p>
                        <p className="font-heading text-lg font-semibold">
                          {href ? (
                            <Link href={href} className="hover:text-terracotta">
                              {m.title}
                            </Link>
                          ) : (
                            m.title
                          )}
                        </p>
                        {m.detail && <p className="text-sm text-muted-foreground">{m.detail}</p>}
                      </div>
                    </li>
                  );
                })}
              </ul>
              {data.total > data.highlights.length && (
                <p className="text-sm text-muted-foreground">
                  {plural(data.total - data.highlights.length, "more moment")} in this period are on your{" "}
                  <Link href="/journey" className="text-terracotta underline-offset-4 hover:underline">
                    timeline
                  </Link>
                  .
                </p>
              )}
            </section>
          )}
        </div>
      )}
    </>
  );
}
