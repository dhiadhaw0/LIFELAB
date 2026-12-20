"use client";

import { ChevronLeft, ChevronRight, Hammer, Plus, Search } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { SelectField } from "@/components/common/select-field";
import { Button, buttonVariants } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { useDebouncedValue } from "@/lib/use-debounced-value";
import { cn } from "@/lib/utils";
import { useProjectCategories, useProjects } from "../hooks";
import { DIFFICULTY_LABEL, STATUS_LABEL, type Difficulty, type ProjectFilters, type ProjectStatus } from "../types";
import { CreateDashboard } from "./create-dashboard";
import { ProjectCard } from "./project-card";

const PAGE_SIZE = 12;
const STATUS_TABS: { value: ProjectStatus | ""; label: string }[] = [
  { value: "", label: "All" },
  { value: "IN_PROGRESS", label: STATUS_LABEL.IN_PROGRESS },
  { value: "PLANNED", label: STATUS_LABEL.PLANNED },
  { value: "PAUSED", label: STATUS_LABEL.PAUSED },
  { value: "COMPLETED", label: STATUS_LABEL.COMPLETED },
];

type Sort = NonNullable<ProjectFilters["sort"]>;
const SORTS: { value: Sort; label: string; dir: "asc" | "desc" }[] = [
  { value: "updated", label: "Recently updated", dir: "desc" },
  { value: "created", label: "Recently added", dir: "desc" },
  { value: "title", label: "Title (A to Z)", dir: "asc" },
  { value: "target", label: "Expected date", dir: "asc" },
  { value: "progress", label: "Most progress", dir: "desc" },
];

export function CreateHome() {
  const categories = useProjectCategories();
  const [status, setStatus] = useState<ProjectStatus | "">("");
  const [category, setCategory] = useState("");
  const [difficulty, setDifficulty] = useState<Difficulty | "">("");
  const [search, setSearch] = useState("");
  const [sort, setSort] = useState<Sort>("updated");
  const [page, setPage] = useState(0);
  const q = useDebouncedValue(search.trim(), 300);

  const filters: ProjectFilters = {
    status: status || undefined,
    category: category || undefined,
    difficulty: difficulty || undefined,
    q: q || undefined,
    sort,
    dir: SORTS.find((s) => s.value === sort)?.dir ?? "desc",
    page,
    size: PAGE_SIZE,
  };
  const projects = useProjects(filters);
  const filtering = Boolean(status || category || difficulty || q);
  const data = projects.data;

  // Any filter change goes back to the first page.
  const reset = <T,>(set: (v: T) => void) => (v: T) => {
    set(v);
    setPage(0);
  };

  return (
    <>
      <PageHeader
        eyebrow="Create"
        title="Your workshop"
        description="Woodworking, painting, ceramics and everything else you make with your hands, documented step by step."
        action={
          <Link href="/create/new" className={cn(buttonVariants(), "h-9 px-4")}>
            <Plus aria-hidden /> New project
          </Link>
        }
      />

      <CreateDashboard />

      <div role="tablist" aria-label="Project status" className="mb-5 flex gap-1 overflow-x-auto rounded-xl bg-sand/70 p-1 sm:w-fit">
        {STATUS_TABS.map((t) => (
          <button
            key={t.label}
            role="tab"
            type="button"
            aria-selected={status === t.value}
            onClick={() => reset(setStatus)(t.value)}
            className={`flex-1 rounded-lg px-4 py-1.5 text-sm font-medium whitespace-nowrap transition sm:flex-none ${
              status === t.value ? "bg-card shadow-soft" : "text-muted-foreground hover:text-foreground"
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      <section aria-label="Filters" className="mb-8 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <div className="space-y-1.5">
          <Label htmlFor="search-projects">Search</Label>
          <div className="relative">
            <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden />
            <Input
              id="search-projects"
              type="search"
              value={search}
              placeholder="Title or description"
              onChange={(e) => reset(setSearch)(e.target.value)}
              className="h-10 pl-9"
            />
          </div>
        </div>
        <SelectField label="Category" value={category} onChange={(e) => reset(setCategory)(e.target.value)}>
          <option value="">Any category</option>
          {categories.data?.map((c) => (
            <option key={c.category} value={c.category}>
              {c.category} ({c.count})
            </option>
          ))}
        </SelectField>
        <SelectField label="Difficulty" value={difficulty} onChange={(e) => reset(setDifficulty)(e.target.value as Difficulty | "")}>
          <option value="">Any difficulty</option>
          {(Object.keys(DIFFICULTY_LABEL) as Difficulty[]).map((d) => (
            <option key={d} value={d}>
              {DIFFICULTY_LABEL[d]}
            </option>
          ))}
        </SelectField>
        <SelectField label="Sort by" value={sort} onChange={(e) => reset(setSort)(e.target.value as Sort)}>
          {SORTS.map((s) => (
            <option key={s.value} value={s.value}>
              {s.label}
            </option>
          ))}
        </SelectField>
      </section>

      {projects.isPending && (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-busy="true" aria-label="Loading your projects">
          <Skeleton className="h-64 rounded-3xl" />
          <Skeleton className="h-64 rounded-3xl" />
          <Skeleton className="hidden h-64 rounded-3xl lg:block" />
        </div>
      )}
      {projects.isError && <FormAlert>Could not load your projects. Please try again.</FormAlert>}

      {data && data.items.length === 0 && (
        <EmptyState
          icon={<Hammer />}
          title={filtering ? "No project matches those filters" : "Your workshop is empty"}
          description={
            filtering ? "Try removing a filter or searching for something else." : "Start with the idea you keep coming back to. You can add the details later."
          }
          action={
            filtering ? undefined : (
              <Link href="/create/new" className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
                Start your first project
              </Link>
            )
          }
        />
      )}

      {data && data.items.length > 0 && (
        <div className={projects.isPlaceholderData ? "opacity-60 transition-opacity" : "transition-opacity"}>
          <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-label="Projects">
            {data.items.map((p) => (
              <ProjectCard key={p.id} project={p} />
            ))}
          </ul>

          {data.totalPages > 1 && (
            <nav aria-label="Pages" className="mt-6 flex items-center justify-between text-sm">
              <Button variant="ghost" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                <ChevronLeft aria-hidden /> Previous
              </Button>
              <span className="text-muted-foreground">
                Page {data.page + 1} of {data.totalPages}
              </span>
              <Button variant="ghost" disabled={data.last} onClick={() => setPage((p) => p + 1)}>
                Next <ChevronRight aria-hidden />
              </Button>
            </nav>
          )}
        </div>
      )}
    </>
  );
}
