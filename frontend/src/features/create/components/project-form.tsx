"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm, useWatch } from "react-hook-form";
import { FormAlert } from "@/components/common/form-alert";
import { SelectField } from "@/components/common/select-field";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { CoverPicker } from "@/features/write/components/cover-picker";
import { isApiError } from "@/lib/api/errors";
import { createApi, fileIdFromUrl, toProjectInput } from "../api";
import { useCreateProject, useProjectCategories, useUpdateProject } from "../hooks";
import { blankToUndefined, moneyOrUndefined, projectSchema, TEXT_MAX, type ProjectFormValues } from "../schemas";
import { CATEGORY_SUGGESTIONS, DIFFICULTY_LABEL, STATUS_LABEL, type Difficulty, type Project, type ProjectInput, type ProjectStatus } from "../types";

const STATUSES: ProjectStatus[] = ["PLANNED", "IN_PROGRESS", "PAUSED", "COMPLETED"];

function messageFor(error: unknown): string {
  if (isApiError(error)) {
    if (error.status === 409) return "This project was changed somewhere else. Reload the page to see the latest version, then try again.";
    return error.message;
  }
  return "Could not save the project. Please try again.";
}

/**
 * Create or edit a project. Editing keeps the notes and final result (they have their own section on the project page)
 * by building the full PUT body from the project as the server last returned it.
 */
export function ProjectForm({ project, onSaved, onCancel }: { project?: Project; onSaved: (project: Project) => void; onCancel?: () => void }) {
  const categories = useProjectCategories();
  const create = useCreateProject();
  const update = useUpdateProject(project?.id ?? "");
  const [cover, setCover] = useState<{ id: string | undefined; url: string | undefined }>({
    id: fileIdFromUrl(project?.coverUrl),
    url: project?.coverUrl,
  });

  const {
    register,
    handleSubmit,
    control,
    formState: { errors },
  } = useForm<ProjectFormValues>({
    resolver: zodResolver(projectSchema),
    defaultValues: {
      title: project?.title ?? "",
      description: project?.description ?? "",
      category: project?.category ?? "",
      status: project?.status ?? "PLANNED",
      difficulty: project?.difficulty ?? "",
      startDate: project?.startDate ?? "",
      targetDate: project?.targetDate ?? "",
      completedOn: project?.completedOn ?? "",
      estimatedBudget: project?.estimatedBudget !== undefined ? String(project.estimatedBudget) : "",
      budgetCurrency: project?.budgetCurrency ?? "EUR",
    },
  });
  const status = useWatch({ control, name: "status" });
  const mutation = project ? update : create;

  const suggestions = [...new Set([...(categories.data?.map((c) => c.category) ?? []), ...CATEGORY_SUGGESTIONS])];

  function onSubmit(v: ProjectFormValues) {
    const fields: Partial<ProjectInput> = {
      title: v.title,
      description: blankToUndefined(v.description),
      category: blankToUndefined(v.category),
      status: v.status,
      difficulty: v.difficulty === "" ? undefined : v.difficulty,
      startDate: blankToUndefined(v.startDate),
      targetDate: blankToUndefined(v.targetDate),
      completedOn: v.status === "COMPLETED" ? blankToUndefined(v.completedOn) : undefined,
      estimatedBudget: moneyOrUndefined(v.estimatedBudget),
      budgetCurrency: v.budgetCurrency.toUpperCase(),
      coverFileId: cover.id,
    };
    const input: ProjectInput = project ? toProjectInput(project, fields) : { title: v.title, ...fields };
    mutation.mutate(input, { onSuccess: onSaved });
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-6">
      {mutation.isError && <FormAlert>{messageFor(mutation.error)}</FormAlert>}

      <div className="grid gap-5 sm:grid-cols-2">
        <div className="sm:col-span-2">
          <TextField label="Title" autoComplete="off" error={errors.title?.message} {...register("title")} />
        </div>
        <div className="space-y-1.5 sm:col-span-2">
          <Label htmlFor="project-description">Description</Label>
          <Textarea
            id="project-description"
            rows={4}
            maxLength={TEXT_MAX}
            placeholder="What are you making, and why?"
            aria-invalid={errors.description ? true : undefined}
            {...register("description")}
          />
          {errors.description && <p className="text-xs font-medium text-destructive">{errors.description.message}</p>}
        </div>
        <div>
          <TextField
            label="Category"
            autoComplete="off"
            list="project-categories"
            hint="Pick a suggestion or type your own."
            error={errors.category?.message}
            {...register("category")}
          />
          <datalist id="project-categories">
            {suggestions.map((c) => (
              <option key={c} value={c} />
            ))}
          </datalist>
        </div>
        <SelectField label="Difficulty" {...register("difficulty")}>
          <option value="">Not set</option>
          {(Object.keys(DIFFICULTY_LABEL) as Difficulty[]).map((d) => (
            <option key={d} value={d}>
              {DIFFICULTY_LABEL[d]}
            </option>
          ))}
        </SelectField>
        <SelectField label="Status" {...register("status")}>
          {STATUSES.map((s) => (
            <option key={s} value={s}>
              {STATUS_LABEL[s]}
            </option>
          ))}
        </SelectField>
        <div className="hidden sm:block" aria-hidden />
        <TextField label="Start date" type="date" error={errors.startDate?.message} {...register("startDate")} />
        <TextField label="Expected completion" type="date" error={errors.targetDate?.message} {...register("targetDate")} />
        {status === "COMPLETED" && (
          <TextField
            label="Completed on"
            type="date"
            hint="Leave empty for today."
            error={errors.completedOn?.message}
            {...register("completedOn")}
          />
        )}
        <TextField
          label="Estimated budget"
          inputMode="decimal"
          autoComplete="off"
          error={errors.estimatedBudget?.message}
          {...register("estimatedBudget")}
        />
        <TextField label="Currency" autoComplete="off" maxLength={3} error={errors.budgetCurrency?.message} {...register("budgetCurrency")} />
      </div>

      <CoverPicker
        coverUrl={cover.url}
        upload={createApi.uploadCover}
        alt="Current project cover"
        imageClassName="aspect-[4/3] h-44 rounded-xl object-cover"
        onChange={(file) => setCover({ id: file?.id, url: file?.url })}
        disabled={mutation.isPending}
      />

      <div className="flex flex-wrap gap-2">
        <Button type="submit" disabled={mutation.isPending}>
          {mutation.isPending ? "Saving…" : project ? "Save changes" : "Create project"}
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
