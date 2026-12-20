"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { ChevronLeft, ChevronRight, Trash2 } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { FormAlert } from "@/components/common/form-alert";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { isApiError } from "@/lib/api/errors";
import { addDays, localToday, mondayOf, weekRange } from "../format";
import { useObjectiveMutations, useWeekObjectives } from "../hooks";
import { objectiveSchema } from "../schemas";
import type { Objective } from "../types";

/** What this week is for: a short list to tick off, one week at a time, with a way to look at the weeks around it. */
export function WeekObjectives() {
  const thisWeek = mondayOf(localToday());
  const [week, setWeek] = useState(thisWeek);
  const data = useWeekObjectives(week);
  const { create, update, remove } = useObjectiveMutations();
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<{ title: string }>({ resolver: zodResolver(objectiveSchema), defaultValues: { title: "" } });

  const failed = create.isError ? create.error : update.isError ? update.error : remove.isError ? remove.error : null;

  function toggle(o: Objective) {
    // A PUT replaces the goal link, so it is sent back unchanged.
    update.mutate({ id: o.id, input: { title: o.title, goalId: o.goalId, done: !o.done } });
  }

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-2">
        <Button type="button" variant="ghost" size="sm" aria-label="Previous week" onClick={() => setWeek(addDays(week, -7))}>
          <ChevronLeft aria-hidden />
        </Button>
        <div className="text-center">
          <p className="text-sm font-medium">{week === thisWeek ? "This week" : weekRange(week, addDays(week, 6))}</p>
          <p className="text-xs text-muted-foreground">
            {week === thisWeek ? weekRange(week, addDays(week, 6)) : (
              <button type="button" className="text-terracotta underline-offset-4 hover:underline" onClick={() => setWeek(thisWeek)}>
                Back to this week
              </button>
            )}
          </p>
        </div>
        <Button type="button" variant="ghost" size="sm" aria-label="Next week" onClick={() => setWeek(addDays(week, 7))}>
          <ChevronRight aria-hidden />
        </Button>
      </div>

      {failed && <FormAlert>{isApiError(failed) ? failed.message : "Something went wrong. Please try again."}</FormAlert>}

      {data.isPending && <Skeleton className="h-20 rounded-2xl" />}
      {data.isError && <FormAlert>Could not load this week. Please try again.</FormAlert>}
      {data.data && (
        <>
          {data.data.items.length === 0 ? (
            <p className="text-sm text-muted-foreground">Nothing planned for this week yet. One or two things that matter are plenty.</p>
          ) : (
            <>
              <ul className="space-y-2.5" aria-label="Objectives of the week">
                {data.data.items.map((o) => (
                  <li key={o.id} className="flex items-center gap-3">
                    <input
                      id={`objective-${o.id}`}
                      type="checkbox"
                      checked={o.done}
                      disabled={update.isPending}
                      onChange={() => toggle(o)}
                      className="size-5 shrink-0 accent-terracotta"
                    />
                    <label htmlFor={`objective-${o.id}`} className="min-w-0 flex-1 text-sm">
                      <span className={o.done ? "text-muted-foreground line-through" : ""}>{o.title}</span>
                      {o.goalId && o.goalTitle && (
                        <Link href={`/grow/goals/${o.goalId}`} className="ml-2 text-xs text-terracotta underline-offset-4 hover:underline">
                          {o.goalTitle}
                        </Link>
                      )}
                    </label>
                    <Button
                      type="button"
                      variant="ghost"
                      size="sm"
                      aria-label={`Delete objective: ${o.title}`}
                      disabled={remove.isPending}
                      onClick={() => remove.mutate(o.id)}
                    >
                      <Trash2 aria-hidden />
                    </Button>
                  </li>
                ))}
              </ul>
              <p className="text-xs text-muted-foreground">
                {data.data.done} of {data.data.total} done
              </p>
            </>
          )}
        </>
      )}

      <form
        className="flex items-start gap-2"
        noValidate
        onSubmit={handleSubmit((v) => create.mutate({ title: v.title, weekStart: week }, { onSuccess: () => reset() }))}
      >
        <div className="min-w-0 flex-1 space-y-1">
          <Label htmlFor="new-objective" className="sr-only">
            New objective
          </Label>
          <Input
            id="new-objective"
            placeholder="Add an objective for the week"
            autoComplete="off"
            aria-invalid={errors.title ? true : undefined}
            className="h-10"
            {...register("title")}
          />
          {errors.title && <p className="text-xs font-medium text-destructive">{errors.title.message}</p>}
        </div>
        <Button type="submit" variant="secondary" disabled={create.isPending}>
          Add
        </Button>
      </form>
    </div>
  );
}
