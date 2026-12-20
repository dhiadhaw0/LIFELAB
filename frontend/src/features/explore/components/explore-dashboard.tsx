"use client";

import Link from "next/link";
import { MonthBars } from "@/components/common/month-bars";
import { Skeleton } from "@/components/ui/skeleton";
import { whenLabel } from "../format";
import { useExperienceStats } from "../hooks";
import type { ExperienceSummary } from "../types";
import { ExperienceCover } from "./experience-cover";

function Stat({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="rounded-2xl bg-card px-4 py-3 shadow-soft ring-1 ring-border">
      <p className="text-2xl font-semibold tabular-nums">{value}</p>
      <p className="text-xs text-muted-foreground">{label}</p>
    </div>
  );
}

function MiniList({ items, empty }: { items: ExperienceSummary[]; empty: string }) {
  if (items.length === 0) return <p className="text-sm text-muted-foreground">{empty}</p>;
  return (
    <ul className="space-y-4">
      {items.map((e) => (
        <li key={e.id} className="flex items-center gap-3">
          <ExperienceCover url={e.coverUrl} title={e.title} className="w-16 shrink-0 rounded-lg" />
          <div className="min-w-0 flex-1">
            <Link href={`/explore/${e.id}`} className="block truncate text-sm font-medium hover:text-terracotta">
              {e.title}
            </Link>
            <p className="truncate text-xs text-muted-foreground">{[e.location, whenLabel(e.status, e.startDate, e.endDate)].filter(Boolean).join(" · ")}</p>
          </div>
        </li>
      ))}
    </ul>
  );
}

export function ExploreDashboard() {
  const { data, isPending, isError } = useExperienceStats();

  if (isPending) return <Skeleton className="mb-8 h-40 rounded-3xl" aria-busy="true" aria-label="Loading your journal overview" />;
  if (isError || !data) return null; // the list below reports its own load errors
  if (data.total === 0) return null;

  return (
    <section aria-label="Journal overview" className="mb-10 space-y-5">
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
        <Stat label="Visited" value={data.done} />
        <Stat label="Planned" value={data.planned} />
        <Stat label="On the wishlist" value={data.wishlist} />
        <Stat label="Favourites" value={data.favorites} />
      </div>

      <div className="grid gap-5 lg:grid-cols-3">
        <div className="rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
          <h2 className="mb-3 font-heading text-lg font-semibold">Coming up</h2>
          <MiniList items={data.upcoming} empty="Nothing planned yet. Move something from your wishlist when you are ready." />
        </div>
        <div className="rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
          <h2 className="mb-3 font-heading text-lg font-semibold">Recently visited</h2>
          <MiniList items={data.recent} empty="Places you have been will appear here." />
        </div>
        <div className="rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
          <h2 className="mb-3 font-heading text-lg font-semibold">Visited per month</h2>
          <MonthBars months={data.visitedPerMonth} label="Experiences visited per month" noun="experience" verb="visited" />
          <p className="mt-4 text-xs text-muted-foreground">
            {data.visitedThisYear} visited this year · {data.photos} {data.photos === 1 ? "photo" : "photos"}
          </p>
        </div>
      </div>
    </section>
  );
}
