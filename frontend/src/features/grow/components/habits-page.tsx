"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { Archive, ArchiveRestore, Pencil, Repeat } from "lucide-react";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { ConfirmButton } from "@/components/common/confirm-button";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { isApiError } from "@/lib/api/errors";
import { toHabitInput } from "../api";
import { formatDay, lastDays, localToday, plural, weekdayNarrow, weekProgress } from "../format";
import { useHabitMutations, useHabits } from "../hooks";
import { blankToUndefined, habitSchema, type HabitFormValues } from "../schemas";
import type { Habit } from "../types";

function messageFor(error: unknown): string {
  if (isApiError(error)) {
    if (error.status === 409) return "This habit was changed somewhere else. Reload the page to see the latest version.";
    return error.message;
  }
  return "Something went wrong. Please try again.";
}

function TargetSelect({ id, value, onChange }: { id: string; value: number; onChange: (n: number) => void }) {
  return (
    <div className="space-y-1.5">
      <Label htmlFor={id}>Days a week</Label>
      <select
        id={id}
        value={value}
        onChange={(e) => onChange(Number(e.target.value))}
        className="h-10 w-full rounded-lg border border-input bg-transparent px-2.5 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
      >
        {[7, 6, 5, 4, 3, 2, 1].map((n) => (
          <option key={n} value={n}>
            {n === 7 ? "Every day" : n === 1 ? "1 day" : `${n} days`}
          </option>
        ))}
      </select>
    </div>
  );
}

/** Create or edit a habit. */
function HabitForm({ habit, onDone }: { habit?: Habit; onDone: () => void }) {
  const { create, update } = useHabitMutations();
  const mutation = habit ? update : create;
  const [target, setTarget] = useState(habit?.targetPerWeek ?? 7);
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<Omit<HabitFormValues, "targetPerWeek">>({
    resolver: zodResolver(habitSchema.omit({ targetPerWeek: true })),
    defaultValues: { name: habit?.name ?? "", description: habit?.description ?? "" },
  });
  const idBase = habit ? `habit-${habit.id}` : "new-habit";

  return (
    <form
      noValidate
      className="space-y-4"
      onSubmit={handleSubmit((v) => {
        const fields = { name: v.name, description: blankToUndefined(v.description), targetPerWeek: target };
        if (habit) {
          update.mutate({ id: habit.id, input: toHabitInput(habit, fields) }, { onSuccess: onDone });
        } else {
          create.mutate(fields, {
            onSuccess: () => {
              reset();
              setTarget(7);
              onDone();
            },
          });
        }
      })}
    >
      {mutation.isError && <FormAlert>{messageFor(mutation.error)}</FormAlert>}
      <div className="grid gap-4 sm:grid-cols-[1fr_12rem]">
        <TextField label="Habit" autoComplete="off" placeholder="Stretch for ten minutes" error={errors.name?.message} {...register("name")} />
        <TargetSelect id={`${idBase}-target`} value={target} onChange={setTarget} />
        <div className="sm:col-span-2">
          <TextField label="Note (optional)" autoComplete="off" error={errors.description?.message} {...register("description")} />
        </div>
      </div>
      <div className="flex gap-2">
        <Button type="submit" disabled={mutation.isPending}>
          {mutation.isPending ? "Saving…" : habit ? "Save changes" : "Add habit"}
        </Button>
        {habit && (
          <Button type="button" variant="ghost" onClick={onDone}>
            Cancel
          </Button>
        )}
      </div>
    </form>
  );
}

/** The last two weeks as a row of days. Each day can be ticked or unticked; an empty day is just empty. */
function DaysStrip({ habit }: { habit: Habit }) {
  const { mark, unmark } = useHabitMutations();
  const today = localToday();
  const done = new Set(habit.doneDates);
  const busy = mark.isPending || unmark.isPending;

  return (
    <div className="space-y-1">
      <ol aria-label={`Last 14 days of ${habit.name}`} className="flex gap-1">
        {lastDays(today, 14).map((day, i) => {
          const isDone = done.has(day);
          return (
            // A phone is too narrow for two weeks of 24px buttons: it shows the last week, wider screens both.
            <li key={day} className={`${i < 7 ? "hidden sm:flex" : "flex"} flex-1 flex-col items-center gap-1`}>
              <button
                type="button"
                aria-pressed={isDone}
                aria-label={`${habit.name} on ${formatDay(day)}`}
                disabled={busy || habit.archived}
                onClick={() => (isDone ? unmark.mutate({ id: habit.id, date: day }) : mark.mutate({ id: habit.id, date: day }))}
                className={`size-6 rounded-full transition focus-visible:ring-3 focus-visible:ring-ring/50 focus-visible:outline-none disabled:opacity-60 ${
                  isDone ? "bg-terracotta" : "bg-sand hover:bg-sand/70"
                } ${day === today ? "ring-2 ring-terracotta/50 ring-offset-2 ring-offset-card" : ""}`}
              />
              <span aria-hidden className="text-[10px] text-muted-foreground">
                {weekdayNarrow(day)}
              </span>
            </li>
          );
        })}
      </ol>
      {(mark.isError || unmark.isError) && <FormAlert>Could not update that day. Please try again.</FormAlert>}
    </div>
  );
}

function HabitCard({ habit }: { habit: Habit }) {
  const { update, remove } = useHabitMutations();
  const [editing, setEditing] = useState(false);

  if (editing) {
    return (
      <li className="rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
        <HabitForm habit={habit} onDone={() => setEditing(false)} />
      </li>
    );
  }

  return (
    <li className="space-y-4 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div className="min-w-0">
          <h3 className="font-heading text-lg font-semibold">{habit.name}</h3>
          {habit.description && <p className="text-sm text-muted-foreground">{habit.description}</p>}
        </div>
        <div className="text-right text-sm">
          <p className="font-medium">{weekProgress(habit.weekCount, habit.targetPerWeek)}</p>
          <p className="text-xs text-muted-foreground">
            {habit.currentStreak >= 2 ? `${plural(habit.currentStreak, "day")} in a row · ` : ""}
            {plural(habit.last30Count, "day")} in the last 30
          </p>
        </div>
      </div>

      <DaysStrip habit={habit} />

      {(update.isError || remove.isError) && <FormAlert>{messageFor(update.error ?? remove.error)}</FormAlert>}
      <div className="flex flex-wrap gap-1">
        {!habit.archived && (
          <Button type="button" size="sm" variant="ghost" onClick={() => setEditing(true)}>
            <Pencil aria-hidden /> Edit
          </Button>
        )}
        <Button
          type="button"
          size="sm"
          variant="ghost"
          disabled={update.isPending}
          onClick={() => update.mutate({ id: habit.id, input: toHabitInput(habit, { archived: !habit.archived }) })}
        >
          {habit.archived ? <ArchiveRestore aria-hidden /> : <Archive aria-hidden />} {habit.archived ? "Restore" : "Archive"}
        </Button>
        <ConfirmButton size="sm" label="Delete" confirmLabel="Yes, delete this habit" disabled={remove.isPending} onConfirm={() => remove.mutate(habit.id)} />
      </div>
    </li>
  );
}

export function HabitsPage() {
  const active = useHabits(false);
  const [showArchived, setShowArchived] = useState(false);
  const archived = useHabits(true);

  return (
    <>
      <PageHeader
        eyebrow="Grow"
        title="Habits"
        description="Small things you would like to do more often. Tick the days you did them: an empty day is just an empty day, never a failure."
      />

      <section aria-label="New habit" className="mb-8 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
        <h2 className="mb-4 font-heading text-xl font-semibold">New habit</h2>
        <HabitForm onDone={() => undefined} />
      </section>

      {active.isPending && <Skeleton className="h-40 rounded-3xl" aria-busy="true" aria-label="Loading your habits" />}
      {active.isError && <FormAlert>Could not load your habits. Please try again.</FormAlert>}
      {active.data && active.data.length === 0 && (
        <EmptyState icon={<Repeat />} title="No habits yet" description="Start with one that feels easy. You can add more whenever you like." />
      )}
      {active.data && active.data.length > 0 && (
        <ul className="grid gap-4 lg:grid-cols-2" aria-label="Habits">
          {active.data.map((h) => (
            <HabitCard key={h.id} habit={h} />
          ))}
        </ul>
      )}

      <div className="mt-10">
        <Button type="button" variant="ghost" aria-expanded={showArchived} onClick={() => setShowArchived((v) => !v)}>
          {showArchived ? "Hide archived habits" : "Show archived habits"}
        </Button>
        {showArchived && (
          <div className="mt-4">
            {archived.data && archived.data.length === 0 && <p className="text-sm text-muted-foreground">No archived habits.</p>}
            {archived.data && archived.data.length > 0 && (
              <ul className="grid gap-4 lg:grid-cols-2" aria-label="Archived habits">
                {archived.data.map((h) => (
                  <HabitCard key={h.id} habit={h} />
                ))}
              </ul>
            )}
          </div>
        )}
      </div>
    </>
  );
}
