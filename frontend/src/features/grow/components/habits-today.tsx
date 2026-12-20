"use client";

import { Repeat } from "lucide-react";
import Link from "next/link";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { buttonVariants } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { localToday, weekProgress } from "../format";
import { useHabitMutations, useHabits } from "../hooks";

/** The habits for today as a plain checklist. Ticking marks today; ticking again takes the mark off. */
export function HabitsToday() {
  const habits = useHabits(false);
  const { mark, unmark } = useHabitMutations();
  const busy = mark.isPending || unmark.isPending;

  if (habits.isPending) return <Skeleton className="h-24 rounded-2xl" />;
  if (habits.isError) return <FormAlert>Could not load your habits. Please try again.</FormAlert>;

  if (habits.data.length === 0) {
    return (
      <EmptyState
        icon={<Repeat />}
        title="No habits yet"
        description="Pick one small thing you would like to do more often."
        action={
          <Link href="/grow/habits" className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
            Add a habit
          </Link>
        }
      />
    );
  }

  const today = localToday();
  return (
    <div className="space-y-3">
      {(mark.isError || unmark.isError) && <FormAlert>Could not update that habit. Please try again.</FormAlert>}
      <ul className="space-y-3" aria-label="Habits for today">
        {habits.data.map((h) => (
          <li key={h.id} className="flex items-center gap-3">
            <input
              id={`habit-today-${h.id}`}
              type="checkbox"
              checked={h.doneToday}
              disabled={busy}
              onChange={() => (h.doneToday ? unmark.mutate({ id: h.id, date: today }) : mark.mutate({ id: h.id, date: today }))}
              className="size-5 shrink-0 accent-terracotta"
            />
            <label htmlFor={`habit-today-${h.id}`} className="min-w-0 flex-1">
              <span className="block truncate text-sm font-medium">{h.name}</span>
              <span className="block text-xs text-muted-foreground">{weekProgress(h.weekCount, h.targetPerWeek)}</span>
            </label>
          </li>
        ))}
      </ul>
      <Link href="/grow/habits" className="inline-block text-sm text-terracotta underline-offset-4 hover:underline">
        All habits
      </Link>
    </div>
  );
}
