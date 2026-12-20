"use client";

import { BookPlus, ChevronLeft, ChevronRight, Library, Search } from "lucide-react";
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
import { useBookCategories, useBooks } from "../hooks";
import { STATUS_LABEL, type BookFilters, type BookStatus } from "../types";
import { BookCard } from "./book-card";
import { ReadingDashboard } from "./reading-dashboard";

const PAGE_SIZE = 12;
const STATUS_TABS: { value: BookStatus | ""; label: string }[] = [
  { value: "", label: "All" },
  { value: "READING", label: STATUS_LABEL.READING },
  { value: "PLANNED", label: STATUS_LABEL.PLANNED },
  { value: "COMPLETED", label: STATUS_LABEL.COMPLETED },
];

type Sort = NonNullable<BookFilters["sort"]>;
const SORTS: { value: Sort; label: string; dir: "asc" | "desc" }[] = [
  { value: "updated", label: "Recently updated", dir: "desc" },
  { value: "created", label: "Recently added", dir: "desc" },
  { value: "title", label: "Title (A to Z)", dir: "asc" },
  { value: "author", label: "Author (A to Z)", dir: "asc" },
  { value: "rating", label: "Highest rated", dir: "desc" },
];

export function ReadHome() {
  const categories = useBookCategories();
  const [status, setStatus] = useState<BookStatus | "">("");
  const [category, setCategory] = useState("");
  const [search, setSearch] = useState("");
  const [sort, setSort] = useState<Sort>("updated");
  const [page, setPage] = useState(0);
  const q = useDebouncedValue(search.trim(), 300);

  const filters: BookFilters = {
    status: status || undefined,
    category: category || undefined,
    q: q || undefined,
    sort,
    dir: SORTS.find((s) => s.value === sort)?.dir ?? "desc",
    page,
    size: PAGE_SIZE,
  };
  const books = useBooks(filters);
  const filtering = Boolean(status || category || q);
  const data = books.data;

  // Any filter change goes back to the first page.
  const reset = <T,>(set: (v: T) => void) => (v: T) => {
    set(v);
    setPage(0);
  };

  return (
    <>
      <PageHeader
        eyebrow="Read"
        title="Your library"
        description="Books you are reading, have finished, or hope to start, with the notes and quotations you want to keep."
        action={
          <Link href="/read/new" className={cn(buttonVariants(), "h-9 px-4")}>
            <BookPlus aria-hidden /> Add a book
          </Link>
        }
      />

      <ReadingDashboard />

      <div role="tablist" aria-label="Reading status" className="mb-5 flex gap-1 overflow-x-auto rounded-xl bg-sand/70 p-1 sm:w-fit">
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

      <section aria-label="Filters" className="mb-8 grid gap-3 sm:grid-cols-3">
        <div className="space-y-1.5">
          <Label htmlFor="search-books">Search</Label>
          <div className="relative">
            <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden />
            <Input
              id="search-books"
              type="search"
              value={search}
              placeholder="Title or author"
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
        <SelectField label="Sort by" value={sort} onChange={(e) => reset(setSort)(e.target.value as Sort)}>
          {SORTS.map((s) => (
            <option key={s.value} value={s.value}>
              {s.label}
            </option>
          ))}
        </SelectField>
      </section>

      {books.isPending && (
        <div className="grid gap-4 md:grid-cols-2" aria-busy="true" aria-label="Loading your library">
          <Skeleton className="h-40 rounded-3xl" />
          <Skeleton className="h-40 rounded-3xl" />
        </div>
      )}
      {books.isError && <FormAlert>Could not load your library. Please try again.</FormAlert>}

      {data && data.items.length === 0 && (
        <EmptyState
          icon={<Library />}
          title={filtering ? "No book matches those filters" : "Your library is empty"}
          description={
            filtering ? "Try removing a filter or searching for something else." : "Add the book you are reading, or one you would like to read next."
          }
          action={
            filtering ? undefined : (
              <Link href="/read/new" className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
                Add your first book
              </Link>
            )
          }
        />
      )}

      {data && data.items.length > 0 && (
        <div className={books.isPlaceholderData ? "opacity-60 transition-opacity" : "transition-opacity"}>
          <ul className="grid gap-4 md:grid-cols-2" aria-label="Books">
            {data.items.map((b) => (
              <BookCard key={b.id} book={b} />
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
