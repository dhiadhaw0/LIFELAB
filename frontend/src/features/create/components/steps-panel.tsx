"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { ArrowDown, ArrowUp, ListChecks, Pencil } from "lucide-react";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { ConfirmButton } from "@/components/common/confirm-button";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { isApiError } from "@/lib/api/errors";
import { move, stepProgress } from "../format";
import { useProjectParts } from "../hooks";
import { blankToUndefined, stepSchema, type StepFormValues } from "../schemas";
import type { Project, Step, StepInput } from "../types";

function StepForm({
  initial,
  submitLabel,
  pending,
  error,
  onSubmit,
  onCancel,
}: {
  initial?: Step;
  submitLabel: string;
  pending: boolean;
  error: unknown;
  onSubmit: (input: StepInput) => void;
  onCancel?: () => void;
}) {
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<StepFormValues>({
    resolver: zodResolver(stepSchema),
    defaultValues: { title: initial?.title ?? "", description: initial?.description ?? "" },
  });
  const suffix = initial?.id ?? "new";

  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={handleSubmit((v) => {
        onSubmit({ title: v.title, description: blankToUndefined(v.description) });
        if (!initial) reset({ title: "", description: "" });
      })}
    >
      {error != null && <FormAlert>{isApiError(error) ? error.message : "Could not save. Please try again."}</FormAlert>}
      <TextField label={initial ? "Step title" : "New step"} autoComplete="off" error={errors.title?.message} {...register("title")} />
      <div className="space-y-1.5">
        <Label htmlFor={`step-details-${suffix}`}>Details (optional)</Label>
        <Textarea id={`step-details-${suffix}`} rows={3} {...register("description")} />
        {errors.description && <p className="text-xs font-medium text-destructive">{errors.description.message}</p>}
      </div>
      <div className="flex gap-2">
        <Button type="submit" size="sm" disabled={pending}>
          {submitLabel}
        </Button>
        {onCancel && (
          <Button type="button" size="sm" variant="ghost" onClick={onCancel}>
            Cancel
          </Button>
        )}
      </div>
    </form>
  );
}

/** The project's stages, in order. Ticking one moves the project's progress; photos can be tied to a stage. */
export function StepsPanel({ project }: { project: Project }) {
  const { addStep, updateStep, deleteStep, reorderSteps } = useProjectParts(project.id);
  const [editing, setEditing] = useState<string | null>(null);
  const ids = project.steps.map((s) => s.id);
  const done = project.steps.filter((s) => s.done).length;
  const busy = updateStep.isPending || deleteStep.isPending || reorderSteps.isPending;
  const error = updateStep.error ?? deleteStep.error ?? reorderSteps.error;

  return (
    <section aria-label="Steps" className="space-y-4">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <h2 className="font-heading text-2xl font-semibold">Steps</h2>
        <p className="text-sm text-muted-foreground">{stepProgress(done, project.steps.length)}</p>
      </div>

      {error != null && <FormAlert>{isApiError(error) ? error.message : "Something went wrong. Please try again."}</FormAlert>}

      {project.steps.length === 0 ? (
        <EmptyState icon={<ListChecks />} title="No steps yet" description="Break the project into stages. Ticking them off moves the progress bar." />
      ) : (
        <ol className="space-y-3">
          {project.steps.map((s, i) => (
            <li key={s.id} className="rounded-2xl bg-card p-4 shadow-soft ring-1 ring-border">
              {editing === s.id ? (
                <StepForm
                  initial={s}
                  submitLabel="Save step"
                  pending={updateStep.isPending}
                  error={updateStep.error}
                  onSubmit={(input) => updateStep.mutate({ stepId: s.id, input }, { onSuccess: () => setEditing(null) })}
                  onCancel={() => setEditing(null)}
                />
              ) : (
                <div className="flex gap-3">
                  <input
                    type="checkbox"
                    id={`step-${s.id}`}
                    checked={s.done}
                    disabled={busy}
                    onChange={(e) => updateStep.mutate({ stepId: s.id, input: { title: s.title, description: s.description, done: e.target.checked } })}
                    className="mt-1 size-5 shrink-0 accent-terracotta"
                  />
                  <div className="min-w-0 flex-1">
                    <label htmlFor={`step-${s.id}`} className={`block font-medium ${s.done ? "text-muted-foreground line-through" : ""}`}>
                      {s.title}
                    </label>
                    {s.description && <p className="mt-1 text-sm whitespace-pre-line text-muted-foreground">{s.description}</p>}
                    <div className="mt-2 flex flex-wrap gap-1">
                      <Button
                        type="button"
                        size="sm"
                        variant="ghost"
                        aria-label={`Move “${s.title}” up`}
                        disabled={i === 0 || busy}
                        onClick={() => reorderSteps.mutate(move(ids, i, -1))}
                      >
                        <ArrowUp aria-hidden />
                      </Button>
                      <Button
                        type="button"
                        size="sm"
                        variant="ghost"
                        aria-label={`Move “${s.title}” down`}
                        disabled={i === project.steps.length - 1 || busy}
                        onClick={() => reorderSteps.mutate(move(ids, i, 1))}
                      >
                        <ArrowDown aria-hidden />
                      </Button>
                      <Button type="button" size="sm" variant="ghost" aria-label={`Edit “${s.title}”`} onClick={() => setEditing(s.id)}>
                        <Pencil aria-hidden /> Edit
                      </Button>
                      <ConfirmButton size="sm" label="Delete" confirmLabel="Yes, delete" disabled={busy} onConfirm={() => deleteStep.mutate(s.id)} />
                    </div>
                  </div>
                </div>
              )}
            </li>
          ))}
        </ol>
      )}

      <div className="rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
        <StepForm submitLabel="Add step" pending={addStep.isPending} error={addStep.error} onSubmit={(input) => addStep.mutate(input)} />
      </div>
    </section>
  );
}
