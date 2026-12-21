"use client";

import { ChevronLeft, ChevronRight } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { FormAlert } from "@/components/common/form-alert";
import { MonthBars } from "@/components/common/month-bars";
import { PageHeader } from "@/components/common/page-header";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { currentYear } from "@/features/journey/format";
import { useRecap } from "@/features/journey/hooks";
import { formatStat } from "../format";
import { useStats } from "../hooks";
import { AREA_HREF, AREA_LABEL } from "../types";

function Activity() {
  const thisYear = currentYear();
  const [year, setYear] = useState(thisYear);
  const recap = useRecap(year);
  const data = recap.data;
  return (
    <section aria-labelledby="activity-h" className="rounded-3xl bg-card p-6 shadow-soft ring-1 ring-border">
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 id="activity-h" className="font-heading text-2xl font-semibold">
            Your year in milestones
          </h2>
          <p className="text-sm text-muted-foreground">Articles published, books finished, projects completed, goals achieved and moments you noted.</p>
        </div>
        <div className="flex items-center gap-1" role="group" aria-label="Year">
          <Button type="button" variant="ghost" size="sm" aria-label="Previous year" onClick={() => setYear((y) => y - 1)}>
            <ChevronLeft aria-hidden />
          </Button>
          <span className="min-w-14 text-center font-heading text-xl font-semibold tabular-nums" aria-live="polite">
            {year}
          </span>
          <Button type="button" variant="ghost" size="sm" aria-label="Next year" disabled={year >= thisYear} onClick={() => setYear((y) => y + 1)}>
            <ChevronRight aria-hidden />
          </Button>
        </div>
      </div>
      {!data ? (
        recap.isError ? <FormAlert>Could not load this year.</FormAlert> : <Skeleton className="h-32 rounded-2xl" />
      ) : (
        <>
          <MonthBars months={data.months} label={`Milestones per month in ${year}`} noun="milestone" verb="reached" period={`in ${year}`} />
          <p className="mt-4 text-sm text-muted-foreground">
            {data.total} in {year}, on {data.activeDays} different {data.activeDays === 1 ? "day" : "days"}.{" "}
            <Link href="/journey/recap" className="text-terracotta underline underline-offset-4">
              Open the full recap
            </Link>
          </p>
        </>
      )}
    </section>
  );
}

/** Personal statistics: a few headline numbers from every part of LIFELAB, and the year at a glance. Only about you. */
export function StatsPage() {
  const stats = useStats();
  const data = stats.data;
  return (
    <>
      <PageHeader eyebrow="Statistics" title="Your numbers" description="What you have made, read, lived and grown so far. Counted from your own data, and visible only to you." />
      <div className="space-y-8">
        {!data ? (
          stats.isError ? <FormAlert>Could not load your statistics.</FormAlert> : <Skeleton className="h-64 rounded-3xl" aria-busy="true" aria-label="Loading your statistics" />
        ) : (
          data.sections.map((s) => (
            <section key={s.area} aria-labelledby={`stats-${s.area}`}>
              <h2 id={`stats-${s.area}`} className="mb-3 font-heading text-2xl font-semibold">
                <Link href={AREA_HREF[s.area]} className="hover:text-terracotta">
                  {AREA_LABEL[s.area]}
                </Link>
              </h2>
              <dl className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-4">
                {s.stats.map((st) => (
                  <div key={st.key} className="rounded-2xl bg-card px-4 py-3 shadow-soft ring-1 ring-border">
                    <dd className="font-heading text-3xl font-semibold tabular-nums">{formatStat(st)}</dd>
                    <dt className="text-xs text-muted-foreground">{st.label}</dt>
                  </div>
                ))}
              </dl>
            </section>
          ))
        )}
        {/* Only once the numbers above are in place: content that arrives under a placeholder would otherwise be pushed down the page. */}
        {data && <Activity />}
      </div>
    </>
  );
}
