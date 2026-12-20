"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { ArrowLeft, CalendarDays, FileQuestion, PartyPopper, Pencil, Trash2 } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { ConfirmButton } from "@/components/common/confirm-button";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { ProgressBar } from "@/components/common/progress-bar";
import { SelectField } from "@/components/common/select-field";
import { Button, buttonVariants } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { isApiError } from "@/lib/api/errors";
import { cn } from "@/lib/utils";
import { toGoalInput } from "../api";
import { formatDay } from "../format";
import { useGoal, useGoalMutations } from "../hooks";
import { milestoneSchema } from "../schemas";
import { GOAL_STATUS_LABEL, type Goal, type GoalStatus } from "../types";
import { GoalStatusBadge } from "./goal-card";
import { GoalForm } from "./goal-form";

function messageFor(error: unknown): string {
  if (isApiError(error)) {
    if (error.status === 409) return "This goal was changed somewhere else. Reload the page to see the latest version.";
    return error.message;
  }
  return "Something went wrong. Please try again.";
}

/** A hand-set percentage, offered only while the goal has no steps to decide it. */
function ManualProgress({ goal }: { goal: Goal }) {
  const { update } = useGoalMutations();
  const [value, setValue] = useState(String(goal.progressPercent));
  const n = value.trim() === "" ? NaN : Number(value);
  const invalid = !Number.isInteger(n) || n < 0 || n > 100;

  return (
    <form
      className="space-y-2"
      onSubmit={(e) => {
        e.preventDefault();
        if (!invalid && n !== goal.progressPercent) update.mutate({ id: goal.id, input: toGoalInput(goal, { progressPercent: n }) });
      }}
    >
      <div className="flex flex-wrap items-end gap-2">
        <div className="space-y-1.5">
          <Label htmlFor="goal-progress">Progress (%)</Label>
          <input
            id="goal-progress"
            inputMode="numeric"
            autoComplete="off"
            value={value}
            onChange={(e) => setValue(e.target.value)}
            aria-invalid={invalid || undefined}
            className="h-10 w-28 rounded-lg border border-input bg-transparent px-2.5 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 aria-invalid:border-destructive"
          />
        </div>
        <Button type="submit" variant="secondary" disabled={invalid || n === goal.progressPercent || update.isPending}>
          Save progress
        </Button>
      </div>
      <p className={`text-xs ${invalid ? "font-medium text-destructive" : "text-muted-foreground"}`}>
        {invalid ? "Enter a whole number between 0 and 100." : "Add steps and the progress will follow them."}
      </p>
      {update.isError && <FormAlert>{messageFor(update.error)}</FormAlert>}
    </form>
  );
}

function StepsPanel({ goal }: { goal: Goal }) {
  const { addMilestone, updateMilestone, deleteMilestone } = useGoalMutations();
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<{ title: string }>({ resolver: zodResolver(milestoneSchema), defaultValues: { title: "" } });
  const failed = addMilestone.isError ? addMilestone.error : updateMilestone.isError ? updateMilestone.error : deleteMilestone.isError ? deleteMilestone.error : null;

  return (
    <section aria-label="Steps" className="space-y-4">
      <h2 className="font-heading text-2xl font-semibold">Steps</h2>
      {failed && <FormAlert>{messageFor(failed)}</FormAlert>}

      {goal.milestones.length === 0 ? (
        <p className="text-sm text-muted-foreground">No steps yet. Small ones are the easiest to start with.</p>
      ) : (
        <ul className="space-y-2.5" aria-label="Goal steps">
          {goal.milestones.map((m) => (
            <li key={m.id} className="flex items-center gap-3">
              <input
                id={`step-${m.id}`}
                type="checkbox"
                checked={m.done}
                disabled={updateMilestone.isPending}
                onChange={() => updateMilestone.mutate({ id: goal.id, mid: m.id, input: { title: m.title, done: !m.done } })}
                className="size-5 shrink-0 accent-terracotta"
              />
              <label htmlFor={`step-${m.id}`} className={`min-w-0 flex-1 text-sm ${m.done ? "text-muted-foreground line-through" : ""}`}>
                {m.title}
              </label>
              <Button
                type="button"
                variant="ghost"
                size="sm"
                aria-label={`Delete step: ${m.title}`}
                disabled={deleteMilestone.isPending}
                onClick={() => deleteMilestone.mutate({ id: goal.id, mid: m.id })}
              >
                <Trash2 aria-hidden />
              </Button>
            </li>
          ))}
        </ul>
      )}

      <form
        className="flex items-start gap-2"
        noValidate
        onSubmit={handleSubmit((v) => addMilestone.mutate({ id: goal.id, input: { title: v.title } }, { onSuccess: () => reset() }))}
      >
        <div className="min-w-0 flex-1 space-y-1">
          <Label htmlFor="new-step" className="sr-only">
            New step
          </Label>
          <Input id="new-step" placeholder="Add a step" autoComplete="off" aria-invalid={errors.title ? true : undefined} className="h-10" {...register("title")} />
          {errors.title && <p className="text-xs font-medium text-destructive">{errors.title.message}</p>}
        </div>
        <Button type="submit" variant="secondary" disabled={addMilestone.isPending}>
          Add step
        </Button>
      </form>
    </section>
  );
}

function GoalView({ goal }: { goal: Goal }) {
  const router = useRouter();
  const [editing, setEditing] = useState(false);
  const { setStatus, remove } = useGoalMutations();

  if (editing) {
    return (
      <div className="mx-auto max-w-2xl">
        <h1 className="mb-6 font-heading text-3xl font-semibold">Edit goal</h1>
        <GoalForm goal={goal} onSaved={() => setEditing(false)} onCancel={() => setEditing(false)} />
      </div>
    );
  }

  const done = goal.milestones.filter((m) => m.done).length;
  const allDone = goal.milestones.length > 0 && done === goal.milestones.length;

  return (
    <div className="space-y-10">
      <Link href="/grow/goals" className="inline-flex items-center gap-1 text-sm text-muted-foreground hover:text-foreground">
        <ArrowLeft className="size-4" aria-hidden /> Goals
      </Link>

      <header className="space-y-3">
        <h1 className="font-heading text-4xl leading-tight font-semibold">{goal.title}</h1>
        <div className="flex flex-wrap items-center gap-2 text-sm text-muted-foreground">
          <GoalStatusBadge status={goal.status} />
          {goal.category && <span>{goal.category}</span>}
          {goal.status === "ACHIEVED" && goal.achievedOn ? (
            <span className="inline-flex items-center gap-1">
              <CalendarDays className="size-3.5" aria-hidden /> Achieved {formatDay(goal.achievedOn)}
            </span>
          ) : (
            goal.targetDate && (
              <span className="inline-flex items-center gap-1">
                <CalendarDays className="size-3.5" aria-hidden /> Aiming for {formatDay(goal.targetDate)}
              </span>
            )
          )}
        </div>
        {goal.description && <p className="max-w-prose whitespace-pre-line">{goal.description}</p>}
        <div className="flex flex-wrap gap-2 pt-1">
          <Button type="button" variant="secondary" onClick={() => setEditing(true)}>
            <Pencil aria-hidden /> Edit details
          </Button>
          <ConfirmButton
            label="Delete goal"
            confirmLabel="Yes, delete this goal"
            disabled={remove.isPending}
            onConfirm={() => remove.mutate(goal.id, { onSuccess: () => router.push("/grow/goals") })}
          />
        </div>
        {remove.isError && <FormAlert>{messageFor(remove.error)}</FormAlert>}
      </header>

      <section aria-label="Progress" className="space-y-4 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
        <h2 className="font-heading text-2xl font-semibold">Progress</h2>
        <div className="space-y-1.5">
          <ProgressBar percent={goal.progressPercent} label={`Progress on ${goal.title}`} />
          <p className="text-sm text-muted-foreground">
            {goal.progressPercent}%{goal.milestones.length > 0 && ` · ${done} of ${goal.milestones.length} steps`}
          </p>
        </div>

        {allDone && goal.status === "ACTIVE" && (
          <div className="flex flex-wrap items-center gap-3 rounded-2xl bg-sand/60 p-3 text-sm">
            <PartyPopper className="size-5 text-terracotta" aria-hidden />
            <p className="flex-1">Every step is done. Ready to call this goal achieved?</p>
            <Button type="button" size="sm" disabled={setStatus.isPending} onClick={() => setStatus.mutate({ id: goal.id, status: "ACHIEVED" })}>
              Mark as achieved
            </Button>
          </div>
        )}

        <div className="grid gap-5 sm:grid-cols-2">
          {goal.milestones.length === 0 && goal.status !== "ACHIEVED" ? <ManualProgress key={goal.progressPercent} goal={goal} /> : <div className="hidden sm:block" aria-hidden />}
          <div className="space-y-2">
            <SelectField
              label="Status"
              value={goal.status}
              disabled={setStatus.isPending}
              onChange={(e) => setStatus.mutate({ id: goal.id, status: e.target.value as GoalStatus })}
            >
              {(Object.keys(GOAL_STATUS_LABEL) as GoalStatus[]).map((s) => (
                <option key={s} value={s}>
                  {GOAL_STATUS_LABEL[s]}
                </option>
              ))}
            </SelectField>
            <p className="text-xs text-muted-foreground">Pausing or letting go is always fine. Goals change, and so do you.</p>
            {setStatus.isError && <FormAlert>{messageFor(setStatus.error)}</FormAlert>}
          </div>
        </div>
      </section>

      <StepsPanel goal={goal} />
    </div>
  );
}

export function GoalDetail({ id }: { id: string }) {
  const { data: goal, error, isPending, refetch } = useGoal(id);

  if (isPending) {
    return (
      <div className="space-y-5" aria-busy="true" aria-label="Loading goal">
        <Skeleton className="h-10 w-2/3" />
        <Skeleton className="h-48 w-full rounded-3xl" />
      </div>
    );
  }

  if (error || !goal) {
    const notFound = isApiError(error) && error.status === 404;
    return (
      <div className="mx-auto max-w-lg py-16">
        <EmptyState
          icon={<FileQuestion />}
          title={notFound ? "We cannot find that goal" : "Something went wrong"}
          description={notFound ? "It may have been deleted, or it belongs to someone else." : "Check your connection and try again."}
          action={
            notFound ? (
              <Link href="/grow/goals" className={cn(buttonVariants({ variant: "secondary" }), "mt-1")}>
                Back to your goals
              </Link>
            ) : (
              <button className={cn(buttonVariants({ variant: "secondary" }), "mt-1")} onClick={() => refetch()}>
                Try again
              </button>
            )
          }
        />
      </div>
    );
  }

  // Keyed by id so opening another goal always starts from that goal's state.
  return <GoalView key={goal.id} goal={goal} />;
}
