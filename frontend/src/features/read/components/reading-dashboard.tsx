"use client";

import Link from "next/link";
import { Skeleton } from "@/components/ui/skeleton";
import { monthLabel, plural } from "../format";
import { useReadingStats } from "../hooks";
import type { ReadingStats } from "../types";
import { BookCover } from "./book-cover";
import { ProgressBar } from "./progress-bar";

function Stat({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="rounded-2xl bg-card px-4 py-3 shadow-soft ring-1 ring-border">
      <p className="text-2xl font-semibold tabular-nums">{value}</p>
      <p className="text-xs text-muted-foreground">{label}</p>
    </div>
  );
}

/** Completed books per month as plain CSS bars, with a text table for assistive technology. */
export function MonthlyBars({ months }: { months: ReadingStats["completedPerMonth"] }) {
  const max = Math.max(1, ...months.map((m) => m.count));
  const total = months.reduce((n, m) => n + m.count, 0);
  return (
    <figure aria-label="Books completed per month">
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
        {plural(total, "book")} completed in the last 12 months.{" "}
        {months
          .filter((m) => m.count > 0)
          .map((m) => `${monthLabel(m.month)}: ${m.count}`)
          .join(", ")}
      </figcaption>
    </figure>
  );
}

export function ReadingDashboard() {
  const { data, isPending, isError } = useReadingStats();

  if (isPending) return <Skeleton className="mb-8 h-40 rounded-3xl" aria-busy="true" aria-label="Loading reading statistics" />;
  if (isError || !data) return null; // the library below reports its own load errors
  if (data.totalBooks === 0 && data.unreadLinks === 0) return null;

  return (
    <section aria-label="Reading dashboard" className="mb-10 space-y-5">
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
        <Stat label="Reading now" value={data.reading} />
        <Stat label="Completed this year" value={data.completedThisYear} />
        <Stat label="Pages in 30 days" value={data.pagesLast30Days.toLocaleString("en")} />
        <Stat label="Average rating" value={data.averageRating ? data.averageRating.toFixed(1) : "–"} />
      </div>

      <div className="grid gap-5 lg:grid-cols-2">
        <div className="rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
          <h2 className="mb-3 font-heading text-lg font-semibold">Currently reading</h2>
          {data.readingNow.length === 0 ? (
            <p className="text-sm text-muted-foreground">Nothing in progress. Start a book from your library.</p>
          ) : (
            <ul className="space-y-4">
              {data.readingNow.map((b) => (
                <li key={b.id} className="flex items-center gap-3">
                  <BookCover url={b.coverUrl} title={b.title} className="w-10 shrink-0" />
                  <div className="min-w-0 flex-1 space-y-1">
                    <Link href={`/read/${b.id}`} className="block truncate text-sm font-medium hover:text-terracotta">
                      {b.title}
                    </Link>
                    <ProgressBar percent={b.progressPercent} label={`Progress in ${b.title}`} />
                    <p className="text-xs text-muted-foreground">
                      {b.progressPercent !== undefined ? `${b.progressPercent}% · ` : ""}page {b.currentPage}
                    </p>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </div>

        <div className="rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
          <h2 className="mb-3 font-heading text-lg font-semibold">Completed per month</h2>
          <MonthlyBars months={data.completedPerMonth} />
          <p className="mt-4 text-xs text-muted-foreground">
            {plural(data.completed, "book")} completed · {plural(data.totalPagesRead, "page")} read · {plural(data.quotes, "quotation")} ·{" "}
            {plural(data.notes, "note")} · {plural(data.unreadLinks, "unread link")}
          </p>
        </div>
      </div>
    </section>
  );
}
