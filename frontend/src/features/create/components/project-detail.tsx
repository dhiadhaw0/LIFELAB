"use client";

import { ArrowLeft, FileQuestion, PartyPopper, Pencil } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { ConfirmButton } from "@/components/common/confirm-button";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { ProgressBar } from "@/components/common/progress-bar";
import { SelectField } from "@/components/common/select-field";
import { Button, buttonVariants } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { isApiError } from "@/lib/api/errors";
import { cn } from "@/lib/utils";
import { toProjectInput } from "../api";
import { formatDay, formatMoney, stepProgress } from "../format";
import { useDeleteProject, useProject, useSetStatus, useUpdateProject } from "../hooks";
import { STATUS_LABEL, type Project, type ProjectStatus } from "../types";
import { MaterialsPanel } from "./materials-panel";
import { NotesResultPanel } from "./notes-result-panel";
import { PhotosPanel } from "./photos-panel";
import { ProjectCover } from "./project-cover";
import { DifficultyBadge, ProjectStatusBadge } from "./project-badges";
import { ProjectForm } from "./project-form";
import { StepsPanel } from "./steps-panel";

function messageFor(error: unknown): string {
  if (isApiError(error)) {
    if (error.status === 409) return "This project was changed somewhere else. Reload the page to see the latest version.";
    return error.message;
  }
  return "Something went wrong. Please try again.";
}

/** A hand-set percentage, offered only while nothing else decides it (a started project without steps). */
function ManualProgress({ project }: { project: Project }) {
  const update = useUpdateProject(project.id);
  const [value, setValue] = useState(String(project.progressPercent));
  const n = value.trim() === "" ? NaN : Number(value);
  const invalid = !Number.isInteger(n) || n < 0 || n > 100;

  return (
    <form
      className="space-y-2"
      onSubmit={(e) => {
        e.preventDefault();
        if (!invalid && n !== project.progressPercent) update.mutate(toProjectInput(project, { progressPercent: n }));
      }}
    >
      <div className="flex flex-wrap items-end gap-2">
        <div className="space-y-1.5">
          <Label htmlFor="progress-percent">Progress (%)</Label>
          <input
            id="progress-percent"
            inputMode="numeric"
            autoComplete="off"
            value={value}
            onChange={(e) => setValue(e.target.value)}
            aria-invalid={invalid || undefined}
            className="h-10 w-28 rounded-lg border border-input bg-transparent px-2.5 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 aria-invalid:border-destructive"
          />
        </div>
        <Button type="submit" variant="secondary" disabled={invalid || n === project.progressPercent || update.isPending}>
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

function ProjectView({ project }: { project: Project }) {
  const router = useRouter();
  const [editing, setEditing] = useState(false);
  const setStatus = useSetStatus(project.id);
  const remove = useDeleteProject();

  if (editing) {
    return (
      <div className="mx-auto max-w-2xl">
        <h1 className="mb-6 font-heading text-3xl font-semibold">Edit project</h1>
        <ProjectForm project={project} onSaved={() => setEditing(false)} onCancel={() => setEditing(false)} />
      </div>
    );
  }

  const allStepsDone = project.steps.length > 0 && project.steps.every((s) => s.done);
  const offerCompletion = project.status !== "COMPLETED" && (allStepsDone || project.progressPercent === 100);
  const manualProgress = project.steps.length === 0 && (project.status === "IN_PROGRESS" || project.status === "PAUSED");
  const done = project.steps.filter((s) => s.done).length;

  return (
    <div className="space-y-10">
      <Link href="/create" className="inline-flex items-center gap-1 text-sm text-muted-foreground hover:text-foreground">
        <ArrowLeft className="size-4" aria-hidden /> Workshop
      </Link>

      <header className="grid gap-6 md:grid-cols-[minmax(0,18rem)_1fr]">
        <ProjectCover url={project.coverUrl} title={project.title} />
        <div className="min-w-0 space-y-3">
          <h1 className="font-heading text-4xl leading-tight font-semibold">{project.title}</h1>
          <div className="flex flex-wrap items-center gap-2 text-sm text-muted-foreground">
            <ProjectStatusBadge status={project.status} />
            <DifficultyBadge difficulty={project.difficulty} />
            {project.category && <span>{project.category}</span>}
          </div>
          <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 text-sm">
            {project.startDate && (
              <>
                <dt className="text-muted-foreground">Started</dt>
                <dd>{formatDay(project.startDate)}</dd>
              </>
            )}
            {project.targetDate && (
              <>
                <dt className="text-muted-foreground">Expected</dt>
                <dd>{formatDay(project.targetDate)}</dd>
              </>
            )}
            {project.completedOn && (
              <>
                <dt className="text-muted-foreground">Completed</dt>
                <dd>{formatDay(project.completedOn)}</dd>
              </>
            )}
            {project.estimatedBudget !== undefined && (
              <>
                <dt className="text-muted-foreground">Budget</dt>
                <dd>{formatMoney(project.estimatedBudget, project.budgetCurrency)}</dd>
              </>
            )}
          </dl>
          {project.description && <p className="max-w-prose whitespace-pre-line">{project.description}</p>}
          <div className="flex flex-wrap gap-2 pt-2">
            <Button type="button" variant="secondary" onClick={() => setEditing(true)}>
              <Pencil aria-hidden /> Edit details
            </Button>
            <ConfirmButton
              label="Delete project"
              confirmLabel="Yes, delete this project"
              disabled={remove.isPending}
              onConfirm={() => remove.mutate(project.id, { onSuccess: () => router.push("/create") })}
            />
          </div>
          {remove.isError && <FormAlert>{messageFor(remove.error)}</FormAlert>}
        </div>
      </header>

      <section aria-label="Progress" className="space-y-4 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
        <h2 className="font-heading text-2xl font-semibold">Progress</h2>
        <div className="space-y-1.5">
          <ProgressBar percent={project.progressPercent} label={`Progress on ${project.title}`} />
          <p className="text-sm text-muted-foreground">
            {project.progressPercent}% · {stepProgress(done, project.steps.length)}
          </p>
        </div>

        {offerCompletion && (
          <div className="flex flex-wrap items-center gap-3 rounded-2xl bg-sand/60 p-3 text-sm">
            <PartyPopper className="size-5 text-terracotta" aria-hidden />
            <p className="flex-1">Everything is done. Ready to call it finished?</p>
            <Button type="button" size="sm" disabled={setStatus.isPending} onClick={() => setStatus.mutate("COMPLETED")}>
              Mark as completed
            </Button>
          </div>
        )}

        <div className="grid gap-5 sm:grid-cols-2">
          {manualProgress ? <ManualProgress key={project.progressPercent} project={project} /> : <div className="hidden sm:block" aria-hidden />}
          <div className="space-y-2">
            <SelectField
              label="Status"
              value={project.status}
              disabled={setStatus.isPending}
              onChange={(e) => setStatus.mutate(e.target.value as ProjectStatus)}
            >
              {(Object.keys(STATUS_LABEL) as ProjectStatus[]).map((s) => (
                <option key={s} value={s}>
                  {STATUS_LABEL[s]}
                </option>
              ))}
            </SelectField>
            <p className="text-xs text-muted-foreground">Completing a project ticks every step.</p>
            {setStatus.isError && <FormAlert>{messageFor(setStatus.error)}</FormAlert>}
          </div>
        </div>
      </section>

      <StepsPanel project={project} />
      <MaterialsPanel project={project} />
      <PhotosPanel project={project} />
      <NotesResultPanel project={project} />
    </div>
  );
}

export function ProjectDetail({ id }: { id: string }) {
  const { data: project, error, isPending, refetch } = useProject(id);

  if (isPending) {
    return (
      <div className="space-y-5" aria-busy="true" aria-label="Loading project">
        <Skeleton className="h-10 w-2/3" />
        <Skeleton className="h-48 w-full rounded-3xl" />
      </div>
    );
  }

  if (error || !project) {
    const notFound = isApiError(error) && error.status === 404;
    return (
      <div className="mx-auto max-w-lg py-16">
        <EmptyState
          icon={<FileQuestion />}
          title={notFound ? "We cannot find that project" : "Something went wrong"}
          description={notFound ? "It may have been deleted, or it belongs to someone else." : "Check your connection and try again."}
          action={
            notFound ? (
              <Link href="/create" className={cn(buttonVariants({ variant: "secondary" }), "mt-1")}>
                Back to your workshop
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

  // Keyed by id so opening another project always starts from that project's state.
  return <ProjectView key={project.id} project={project} />;
}
