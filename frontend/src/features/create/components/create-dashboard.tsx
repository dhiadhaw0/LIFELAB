"use client";

import Link from "next/link";
import { MonthBars } from "@/components/common/month-bars";
import { ProgressBar } from "@/components/common/progress-bar";
import { Skeleton } from "@/components/ui/skeleton";
import { plural, stepProgress } from "../format";
import { useProjectStats } from "../hooks";
import { ProjectCover } from "./project-cover";

function Stat({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="rounded-2xl bg-card px-4 py-3 shadow-soft ring-1 ring-border">
      <p className="text-2xl font-semibold tabular-nums">{value}</p>
      <p className="text-xs text-muted-foreground">{label}</p>
    </div>
  );
}

export function CreateDashboard() {
  const { data, isPending, isError } = useProjectStats();

  if (isPending) return <Skeleton className="mb-8 h-40 rounded-3xl" aria-busy="true" aria-label="Loading project statistics" />;
  if (isError || !data) return null; // the list below reports its own load errors
  if (data.total === 0) return null;

  return (
    <section aria-label="Workshop overview" className="mb-10 space-y-5">
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
        <Stat label="In progress" value={data.inProgress} />
        <Stat label="Planned" value={data.planned} />
        <Stat label="Completed this year" value={data.completedThisYear} />
        <Stat label="Photos" value={data.photos} />
      </div>

      <div className="grid gap-5 lg:grid-cols-2">
        <div className="rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
          <h2 className="mb-3 font-heading text-lg font-semibold">On the workbench</h2>
          {data.active.length === 0 ? (
            <p className="text-sm text-muted-foreground">Nothing in progress right now. Pick a project and start when you are ready.</p>
          ) : (
            <ul className="space-y-4">
              {data.active.map((p) => (
                <li key={p.id} className="flex items-center gap-3">
                  <ProjectCover url={p.coverUrl} title={p.title} className="w-16 shrink-0 rounded-lg" />
                  <div className="min-w-0 flex-1 space-y-1">
                    <Link href={`/create/${p.id}`} className="block truncate text-sm font-medium hover:text-terracotta">
                      {p.title}
                    </Link>
                    <ProgressBar percent={p.progressPercent} label={`Progress on ${p.title}`} />
                    <p className="text-xs text-muted-foreground">
                      {p.progressPercent}% · {stepProgress(p.stepsDone, p.stepCount)}
                    </p>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </div>

        <div className="rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
          <h2 className="mb-3 font-heading text-lg font-semibold">Finished per month</h2>
          <MonthBars months={data.completedPerMonth} label="Projects completed per month" noun="project" />
          <p className="mt-4 text-xs text-muted-foreground">
            {plural(data.completed, "project")} completed · {plural(data.paused, "project")} paused
          </p>
        </div>
      </div>
    </section>
  );
}
