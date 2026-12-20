"use client";

import { ChevronLeft, ChevronRight, Compass, Plus, Search } from "lucide-react";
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
import { useExperienceCategories, useExperiences } from "../hooks";
import { KIND_LABEL, STATUS_LABEL, type ExperienceFilters, type ExperienceKind, type ExperienceStatus } from "../types";
import { ExperienceCard } from "./experience-card";
import { ExploreDashboard } from "./explore-dashboard";

const PAGE_SIZE = 12;
const STATUS_TABS: { value: ExperienceStatus | ""; label: string }[] = [
  { value: "", label: "All" },
  { value: "WISHLIST", label: STATUS_LABEL.WISHLIST },
  { value: "PLANNED", label: STATUS_LABEL.PLANNED },
  { value: "DONE", label: STATUS_LABEL.DONE },
];

type Sort = NonNullable<ExperienceFilters["sort"]>;
const SORTS: { value: Sort; label: string; dir: "asc" | "desc" }[] = [
  { value: "updated", label: "Recently updated", dir: "desc" },
  { value: "created", label: "Recently added", dir: "desc" },
  { value: "title", label: "Title (A to Z)", dir: "asc" },
  { value: "date", label: "Date (latest first)", dir: "desc" },
  { value: "rating", label: "Best rated", dir: "desc" },
];

export function ExploreHome() {
  const categories = useExperienceCategories();
  const [status, setStatus] = useState<ExperienceStatus | "">("");
  const [kind, setKind] = useState<ExperienceKind | "">("");
  const [category, setCategory] = useState("");
  const [favorite, setFavorite] = useState(false);
  const [search, setSearch] = useState("");
  const [sort, setSort] = useState<Sort>("updated");
  const [page, setPage] = useState(0);
  const q = useDebouncedValue(search.trim(), 300);

  const filters: ExperienceFilters = {
    status: status || undefined,
    kind: kind || undefined,
    category: category || undefined,
    favorite: favorite || undefined,
    q: q || undefined,
    sort,
    dir: SORTS.find((s) => s.value === sort)?.dir ?? "desc",
    page,
    size: PAGE_SIZE,
  };
  const experiences = useExperiences(filters);
  const filtering = Boolean(status || kind || category || favorite || q);
  const data = experiences.data;

  // Any filter change goes back to the first page.
  const reset = <T,>(set: (v: T) => void) => (v: T) => {
    set(v);
    setPage(0);
  };

  return (
    <>
      <PageHeader
        eyebrow="Explore"
        title="Your journal"
        description="Places you have been, trips you are planning and the experiences you dream of, with their photos and your own tips."
        action={
          <Link href="/explore/new" className={cn(buttonVariants(), "h-9 px-4")}>
            <Plus aria-hidden /> New experience
          </Link>
        }
      />

      <ExploreDashboard />

      <div role="tablist" aria-label="Experience status" className="mb-5 flex gap-1 overflow-x-auto rounded-xl bg-sand/70 p-1 sm:w-fit">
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
          <Label htmlFor="search-experiences">Search</Label>
          <div className="relative">
            <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden />
            <Input
              id="search-experiences"
              type="search"
              value={search}
              placeholder="Title, place or notes"
              onChange={(e) => reset(setSearch)(e.target.value)}
              className="h-10 pl-9"
            />
          </div>
        </div>
        <SelectField label="Type" value={kind} onChange={(e) => reset(setKind)(e.target.value as ExperienceKind | "")}>
          <option value="">Any type</option>
          {(Object.keys(KIND_LABEL) as ExperienceKind[]).map((k) => (
            <option key={k} value={k}>
              {KIND_LABEL[k]}
            </option>
          ))}
        </SelectField>
        <SelectField label="Category" value={category} onChange={(e) => reset(setCategory)(e.target.value)}>
          <option value="">Any category</option>
          {categories.data?.map((c) => (
            <option key={c.category} value={c.category}>
              {c.category} ({c.count})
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
        <label className="flex items-center gap-2 text-sm sm:col-span-2 lg:col-span-4">
          <input
            type="checkbox"
            checked={favorite}
            onChange={(e) => reset(setFavorite)(e.target.checked)}
            className="size-4 accent-terracotta"
          />
          Favourites only
        </label>
      </section>

      {experiences.isPending && (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-busy="true" aria-label="Loading your experiences">
          <Skeleton className="h-64 rounded-3xl" />
          <Skeleton className="h-64 rounded-3xl" />
          <Skeleton className="hidden h-64 rounded-3xl lg:block" />
        </div>
      )}
      {experiences.isError && <FormAlert>Could not load your experiences. Please try again.</FormAlert>}

      {data && data.items.length === 0 && (
        <EmptyState
          icon={<Compass />}
          title={filtering ? "Nothing matches those filters" : "Your journal is empty"}
          description={
            filtering
              ? "Try removing a filter or searching for something else."
              : "Start with a place you have loved, or one you dream of seeing. You can add the details later."
          }
          action={
            filtering ? undefined : (
              <Link href="/explore/new" className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
                Add your first experience
              </Link>
            )
          }
        />
      )}

      {data && data.items.length > 0 && (
        <div className={experiences.isPlaceholderData ? "opacity-60 transition-opacity" : "transition-opacity"}>
          <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-label="Experiences">
            {data.items.map((e) => (
              <ExperienceCard key={e.id} experience={e} />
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
