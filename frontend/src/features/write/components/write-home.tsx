"use client";

import { BookHeart, ChevronLeft, ChevronRight, FilePlus2, PenLine, Search, X } from "lucide-react";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { SelectField } from "@/components/common/select-field";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { isApiError } from "@/lib/api/errors";
import { useDebouncedValue } from "@/lib/use-debounced-value";
import { groupByMonth } from "../group";
import { useCategories, useCreatePost, useDeletePost, usePosts, usePostStats } from "../hooks";
import type { PostFilters, PostKind, PostStatus } from "../types";
import { PostCard } from "./post-card";

const PAGE_SIZE = 10;
const KIND_TABS: { value: PostKind | ""; label: string }[] = [
  { value: "", label: "Everything" },
  { value: "ARTICLE", label: "Articles" },
  { value: "JOURNAL", label: "Journal" },
];

function Stat({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="rounded-2xl bg-card px-4 py-3 shadow-soft ring-1 ring-border">
      <p className="text-2xl font-semibold tabular-nums">{value}</p>
      <p className="text-xs text-muted-foreground">{label}</p>
    </div>
  );
}

export function WriteHome() {
  const router = useRouter();
  const create = useCreatePost();
  const remove = useDeletePost();
  const categories = useCategories();
  const stats = usePostStats();

  const [kind, setKind] = useState<PostKind | "">("");
  const [status, setStatus] = useState<PostStatus | "">("");
  const [category, setCategory] = useState("");
  const [tag, setTag] = useState("");
  const [search, setSearch] = useState("");
  const [sort, setSort] = useState<"updated" | "created" | "title">("updated");
  const [page, setPage] = useState(0);
  const q = useDebouncedValue(search.trim(), 300);

  const filters: PostFilters = {
    kind: kind || undefined,
    status: status || undefined,
    category: category || undefined,
    tag: tag || undefined,
    q: q || undefined,
    sort,
    dir: sort === "title" ? "asc" : "desc",
    page,
    size: PAGE_SIZE,
  };
  const posts = usePosts(filters);
  const filtering = Boolean(kind || status || category || tag || q);

  // Any filter change goes back to the first page.
  const reset = <T,>(set: (v: T) => void) => (v: T) => {
    set(v);
    setPage(0);
  };

  function start(k: PostKind) {
    create.mutate(k, { onSuccess: (p) => router.push(`/write/${p.id}`) });
  }

  const data = posts.data;
  const groups = data && sort !== "title" ? groupByMonth(data.items, sort === "created" ? "createdAt" : "updatedAt") : null;

  return (
    <>
      <PageHeader
        eyebrow="Write"
        title="Your writing"
        description="Articles to share, and a private journal that is only ever yours."
        action={
          <div className="flex flex-wrap gap-2">
            <Button onClick={() => start("ARTICLE")} disabled={create.isPending}>
              <FilePlus2 aria-hidden /> New article
            </Button>
            <Button variant="secondary" onClick={() => start("JOURNAL")} disabled={create.isPending}>
              <BookHeart aria-hidden /> New journal entry
            </Button>
          </div>
        }
      />

      {create.isError && (
        <div className="mb-6">
          <FormAlert>{isApiError(create.error) ? create.error.message : "Could not start a new post."}</FormAlert>
        </div>
      )}

      {stats.data && (
        <section aria-label="Writing statistics" className="mb-8 grid grid-cols-2 gap-3 sm:grid-cols-4">
          <Stat label="Drafts" value={stats.data.drafts} />
          <Stat label="Private" value={stats.data.privatePosts} />
          <Stat label="Published" value={stats.data.published} />
          <Stat label="Words written" value={stats.data.totalWords.toLocaleString("en")} />
        </section>
      )}

      <div role="tablist" aria-label="Kind of writing" className="mb-5 flex gap-1 rounded-xl bg-sand/70 p-1 sm:w-fit">
        {KIND_TABS.map((t) => (
          <button
            key={t.label}
            role="tab"
            type="button"
            aria-selected={kind === t.value}
            onClick={() => reset(setKind)(t.value)}
            className={`flex-1 rounded-lg px-4 py-1.5 text-sm font-medium transition sm:flex-none ${
              kind === t.value ? "bg-card shadow-soft" : "text-muted-foreground hover:text-foreground"
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      <section aria-label="Filters" className="mb-8 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <div className="space-y-1.5 sm:col-span-2 lg:col-span-1">
          <Label htmlFor="search-posts">Search</Label>
          <div className="relative">
            <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden />
            <Input
              id="search-posts"
              type="search"
              value={search}
              placeholder="Title or text"
              onChange={(e) => reset(setSearch)(e.target.value)}
              className="h-10 pl-9"
            />
          </div>
        </div>
        <SelectField label="Status" value={status} onChange={(e) => reset(setStatus)(e.target.value as PostStatus | "")}>
          <option value="">Any status</option>
          <option value="DRAFT">Draft</option>
          <option value="PRIVATE">Private</option>
          <option value="PUBLISHED">Published</option>
        </SelectField>
        <SelectField label="Category" value={category} onChange={(e) => reset(setCategory)(e.target.value)}>
          <option value="">Any category</option>
          {categories.data?.map((c) => (
            <option key={c.slug} value={c.slug}>
              {c.name}
            </option>
          ))}
        </SelectField>
        <SelectField label="Sort by" value={sort} onChange={(e) => reset(setSort)(e.target.value as typeof sort)}>
          <option value="updated">Recently edited</option>
          <option value="created">Recently created</option>
          <option value="title">Title (A to Z)</option>
        </SelectField>
      </section>

      {tag && (
        <p className="mb-5 flex items-center gap-2 text-sm">
          Tag:{" "}
          <button
            type="button"
            onClick={() => reset(setTag)("")}
            className="inline-flex items-center gap-1 rounded-full bg-sand px-3 py-1 text-xs"
            aria-label={`Clear tag filter ${tag}`}
          >
            #{tag} <X className="size-3" aria-hidden />
          </button>
        </p>
      )}

      {posts.isPending && (
        <div className="space-y-4" aria-busy="true" aria-label="Loading your writing">
          <Skeleton className="h-32 rounded-3xl" />
          <Skeleton className="h-32 rounded-3xl" />
        </div>
      )}
      {posts.isError && <FormAlert>Could not load your writing. Please try again.</FormAlert>}

      {data && data.items.length === 0 && (
        <EmptyState
          icon={<PenLine />}
          title={filtering ? "Nothing matches those filters" : "Your writing starts here"}
          description={
            filtering
              ? "Try removing a filter or searching for something else."
              : "Start an article to share, or a journal entry that stays private."
          }
          action={
            filtering ? undefined : (
              <Button className="mt-1" onClick={() => start("ARTICLE")} disabled={create.isPending}>
                Write your first article
              </Button>
            )
          }
        />
      )}

      {data && data.items.length > 0 && (
        <div className={posts.isPlaceholderData ? "opacity-60 transition-opacity" : "transition-opacity"}>
          {groups ? (
            groups.map((g) => (
              <section key={g.label} aria-label={g.label} className="mb-8">
                <h2 className="mb-3 text-xs font-medium tracking-[0.18em] text-muted-foreground uppercase">{g.label}</h2>
                <ul className="space-y-3">
                  {g.posts.map((p) => (
                    <PostCard key={p.id} post={p} onTag={reset(setTag)} onDelete={(id) => remove.mutate(id)} deleting={remove.isPending} />
                  ))}
                </ul>
              </section>
            ))
          ) : (
            <ul className="space-y-3">
              {data.items.map((p) => (
                <PostCard key={p.id} post={p} onTag={reset(setTag)} onDelete={(id) => remove.mutate(id)} deleting={remove.isPending} />
              ))}
            </ul>
          )}

          {data.totalPages > 1 && (
            <nav aria-label="Pages" className="mt-6 flex items-center justify-between text-sm">
              <Button variant="ghost" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                <ChevronLeft aria-hidden /> Newer
              </Button>
              <span className="text-muted-foreground">
                Page {data.page + 1} of {data.totalPages}
              </span>
              <Button variant="ghost" disabled={data.last} onClick={() => setPage((p) => p + 1)}>
                Older <ChevronRight aria-hidden />
              </Button>
            </nav>
          )}
        </div>
      )}
    </>
  );
}
