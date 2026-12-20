import { CalendarDays } from "lucide-react";
import Link from "next/link";
import { ProgressBar } from "@/components/common/progress-bar";
import { formatDay, stepProgress } from "../format";
import type { ProjectSummary } from "../types";
import { ProjectCover } from "./project-cover";
import { DifficultyBadge, ProjectStatusBadge } from "./project-badges";

export function ProjectCard({ project }: { project: ProjectSummary }) {
  const date =
    project.status === "COMPLETED" && project.completedOn
      ? `Completed ${formatDay(project.completedOn)}`
      : project.targetDate
        ? `Expected ${formatDay(project.targetDate)}`
        : undefined;
  return (
    <li className="flex flex-col gap-3 rounded-3xl bg-card p-3 shadow-soft ring-1 ring-border transition hover:ring-terracotta/40">
      <ProjectCover url={project.coverUrl} title={project.title} />
      <div className="flex min-w-0 flex-1 flex-col gap-2 px-1.5 pb-1.5">
        <div className="min-w-0">
          <Link
            href={`/create/${project.id}`}
            className="block truncate font-heading text-lg font-semibold hover:text-terracotta focus-visible:text-terracotta focus-visible:outline-none"
          >
            {project.title}
          </Link>
          {project.category && <p className="truncate text-sm text-muted-foreground">{project.category}</p>}
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <ProjectStatusBadge status={project.status} />
          <DifficultyBadge difficulty={project.difficulty} />
        </div>
        <div className="mt-auto space-y-1 pt-1">
          <ProgressBar percent={project.progressPercent} label={`Progress on ${project.title}`} />
          <p className="text-xs text-muted-foreground">
            {project.progressPercent}% · {stepProgress(project.stepsDone, project.stepCount)}
          </p>
          {date && (
            <p className="flex items-center gap-1 text-xs text-muted-foreground">
              <CalendarDays className="size-3.5" aria-hidden /> {date}
            </p>
          )}
        </div>
      </div>
    </li>
  );
}
