"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { FormAlert } from "@/components/common/form-alert";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { isApiError } from "@/lib/api/errors";
import { toGoalInput } from "../api";
import { useGoalMutations } from "../hooks";
import { blankToUndefined, goalSchema, type GoalFormValues } from "../schemas";
import { CATEGORY_SUGGESTIONS, type Goal } from "../types";

function messageFor(error: unknown): string {
  if (isApiError(error)) {
    if (error.status === 409) return "This goal was changed somewhere else. Reload the page to see the latest version, then try again.";
    return error.message;
  }
  return "Could not save the goal. Please try again.";
}

/** Create or edit a goal. Editing keeps the hand-set progress by building the PUT from the goal as the server last returned it. */
export function GoalForm({ goal, onSaved, onCancel }: { goal?: Goal; onSaved: (goal: Goal) => void; onCancel?: () => void }) {
  const { create, update } = useGoalMutations();
  const mutation = goal ? update : create;
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<GoalFormValues>({
    resolver: zodResolver(goalSchema),
    defaultValues: {
      title: goal?.title ?? "",
      description: goal?.description ?? "",
      category: goal?.category ?? "",
      targetDate: goal?.targetDate ?? "",
    },
  });

  function onSubmit(v: GoalFormValues) {
    const fields = {
      title: v.title,
      description: blankToUndefined(v.description),
      category: blankToUndefined(v.category),
      targetDate: blankToUndefined(v.targetDate),
    };
    if (goal) {
      update.mutate({ id: goal.id, input: toGoalInput(goal, fields) }, { onSuccess: onSaved });
    } else {
      create.mutate(fields, { onSuccess: onSaved });
    }
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-5">
      {mutation.isError && <FormAlert>{messageFor(mutation.error)}</FormAlert>}
      <div className="grid gap-5 sm:grid-cols-2">
        <div className="sm:col-span-2">
          <TextField label="Goal" autoComplete="off" placeholder="What would you like to move towards?" error={errors.title?.message} {...register("title")} />
        </div>
        <div>
          <TextField
            label="Category"
            autoComplete="off"
            list="goal-categories"
            hint="Pick a suggestion or type your own."
            error={errors.category?.message}
            {...register("category")}
          />
          <datalist id="goal-categories">
            {CATEGORY_SUGGESTIONS.map((c) => (
              <option key={c} value={c} />
            ))}
          </datalist>
        </div>
        <TextField label="Aiming for" type="date" hint="Optional. A date is a direction, not a deadline." error={errors.targetDate?.message} {...register("targetDate")} />
        <div className="space-y-1.5 sm:col-span-2">
          <Label htmlFor="goal-description">Why it matters (optional)</Label>
          <Textarea id="goal-description" rows={3} maxLength={5000} aria-invalid={errors.description ? true : undefined} {...register("description")} />
          {errors.description && <p className="text-xs font-medium text-destructive">{errors.description.message}</p>}
        </div>
      </div>
      <div className="flex flex-wrap gap-2">
        <Button type="submit" disabled={mutation.isPending}>
          {mutation.isPending ? "Saving…" : goal ? "Save changes" : "Add goal"}
        </Button>
        {onCancel && (
          <Button type="button" variant="ghost" onClick={onCancel}>
            Cancel
          </Button>
        )}
      </div>
    </form>
  );
}
