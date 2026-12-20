"use client";

import { BookHeart, HandHeart, Sparkles } from "lucide-react";
import Link from "next/link";
import type { ReactNode } from "react";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { ProgressBar } from "@/components/common/progress-bar";
import { Skeleton } from "@/components/ui/skeleton";
import { localToday, plural } from "../format";
import { useGrowOverview } from "../hooks";
import { HabitsToday } from "./habits-today";
import { MoodCheckIn } from "./mood-check-in";
import { WeekObjectives } from "./week-objectives";
import { WellbeingNote } from "./wellbeing-note";

function Card({ title, children, action }: { title: string; children: ReactNode; action?: ReactNode }) {
  return (
    <section aria-label={title} className="space-y-4 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
      <div className="flex items-center justify-between gap-2">
        <h2 className="font-heading text-xl font-semibold">{title}</h2>
        {action}
      </div>
      {children}
    </section>
  );
}

function Stat({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="rounded-2xl bg-card px-4 py-3 shadow-soft ring-1 ring-border">
      <p className="text-2xl font-semibold tabular-nums">{value}</p>
      <p className="text-xs text-muted-foreground">{label}</p>
    </div>
  );
}

const WRITE = [
  { kind: "GRATITUDE", label: "Note something you are grateful for", icon: HandHeart },
  { kind: "ACHIEVEMENT", label: "Record something you did today", icon: Sparkles },
  { kind: "REFLECTION", label: "Write a reflection", icon: BookHeart },
];

/** The Grow home: today's check-in, habits and objectives, the goals in focus. Nothing here counts what was missed. */
export function GrowHome() {
  const overview = useGrowOverview();
  const data = overview.data;
  const today = localToday();

  return (
    <>
      <PageHeader eyebrow="Grow" title="Today" description="Small steps, at your own pace. Check in with yourself, tick off what you did, and let the rest wait." />

      {overview.isPending && <Skeleton className="mb-8 h-24 rounded-3xl" aria-busy="true" aria-label="Loading your overview" />}
      {overview.isError && <FormAlert>Could not load your overview. Please try again.</FormAlert>}

      {data && (
        <div className="space-y-5">
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
            <Stat label="Goals in focus" value={data.activeGoals} />
            <Stat label="Habits done today" value={`${data.habitsDoneToday} of ${data.activeHabits}`} />
            <Stat label="Objectives this week" value={`${data.weekObjectivesDone} of ${data.weekObjectivesTotal}`} />
            <Stat label="Achieved this year" value={data.achievedThisYear} />
          </div>

          <div className="grid gap-5 lg:grid-cols-2">
            <Card title="Check in">
              <MoodCheckIn key={today} date={today} existing={data.todayMood} />
            </Card>

            <div className="space-y-5">
              <Card title="Habits today">
                <HabitsToday />
              </Card>
              <Card title="Goals in focus" action={<Link href="/grow/goals" className="text-sm text-terracotta underline-offset-4 hover:underline">All goals</Link>}>
                {data.topGoals.length === 0 ? (
                  <p className="text-sm text-muted-foreground">
                    No goal in focus right now.{" "}
                    <Link href="/grow/goals" className="text-terracotta underline-offset-4 hover:underline">
                      Set one at your own pace.
                    </Link>
                  </p>
                ) : (
                  <ul className="space-y-4" aria-label="Goals in focus">
                    {data.topGoals.map((g) => (
                      <li key={g.id} className="space-y-1">
                        <Link href={`/grow/goals/${g.id}`} className="block truncate text-sm font-medium hover:text-terracotta">
                          {g.title}
                        </Link>
                        <ProgressBar percent={g.progressPercent} label={`Progress on ${g.title}`} />
                        <p className="text-xs text-muted-foreground">{g.progressPercent}%</p>
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
            </div>
          </div>

          <Card title="This week">
            <WeekObjectives />
          </Card>

          <Card title="Write something down">
            <ul className="grid gap-3 sm:grid-cols-3">
              {WRITE.map(({ kind, label, icon: Icon }) => (
                <li key={kind}>
                  <Link
                    href={`/grow/journal?new=${kind}`}
                    className="flex h-full items-start gap-3 rounded-2xl bg-sand/60 p-4 text-sm transition hover:bg-sand focus-visible:ring-3 focus-visible:ring-ring/50 focus-visible:outline-none"
                  >
                    <Icon className="mt-0.5 size-4 shrink-0 text-terracotta" aria-hidden />
                    {label}
                  </Link>
                </li>
              ))}
            </ul>
            <p className="text-xs text-muted-foreground">
              This month: {plural(data.entriesThisMonth.REFLECTION, "reflection")}, {plural(data.entriesThisMonth.GRATITUDE, "gratitude note")},{" "}
              {plural(data.entriesThisMonth.ACHIEVEMENT, "achievement")}, {plural(data.entriesThisMonth.ACTIVITY, "activity", "activities")}.
            </p>
          </Card>

          <WellbeingNote />
        </div>
      )}
    </>
  );
}
