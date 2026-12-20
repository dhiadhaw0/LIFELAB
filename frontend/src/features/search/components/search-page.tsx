"use client";

import { Search } from "lucide-react";
import Link from "next/link";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useEffect, useState } from "react";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { Pager } from "@/features/connect/components/pager";
import { plural } from "@/lib/format";
import { highlight } from "../highlight";
import { MIN_QUERY, useSearch } from "../hooks";
import { SEARCH_KIND_LABEL, SEARCH_MODULE_LABEL, resultHref, type SearchModule, type SearchResult } from "../types";

const MODULES: { value: SearchModule | ""; label: string }[] = [
  { value: "", label: "Everything" },
  ...(Object.keys(SEARCH_MODULE_LABEL) as SearchModule[]).map((m) => ({ value: m, label: SEARCH_MODULE_LABEL[m] })),
];

function Marked({ text, query }: { text: string; query: string }) {
  return (
    <>
      {highlight(text, query).map((p, i) =>
        p.match ? (
          <mark key={i} className="rounded bg-terracotta/15 px-0.5 text-foreground">
            {p.text}
          </mark>
        ) : (
          <span key={i}>{p.text}</span>
        ),
      )}
    </>
  );
}

function Hit({ hit, query }: { hit: SearchResult; query: string }) {
  return (
    <li className="rounded-3xl bg-card p-4 shadow-soft ring-1 ring-border">
      <p className="flex flex-wrap items-center gap-x-2 text-xs text-muted-foreground">
        <span className="font-medium tracking-wide text-terracotta uppercase">{SEARCH_KIND_LABEL[hit.kind]}</span>
        <span>{SEARCH_MODULE_LABEL[hit.module]}</span>
      </p>
      <h3 className="mt-1 font-heading text-lg leading-snug font-semibold">
        <Link href={resultHref(hit)} className="hover:text-terracotta">
          <Marked text={hit.title} query={query} />
        </Link>
      </h3>
      {hit.snippet && (
        <p className="mt-1 max-w-prose text-sm text-muted-foreground">
          <Marked text={hit.snippet} query={query} />
        </p>
      )}
    </li>
  );
}

/** Search across everything you own. The query lives in the address, so a search can be shared with yourself and reloaded. */
export function SearchPage() {
  const router = useRouter();
  const pathname = usePathname();
  const params = useSearchParams();
  const urlQuery = params.get("q") ?? "";
  const [text, setText] = useState(urlQuery);
  const [module, setModule] = useState<SearchModule | "">("");
  const [page, setPage] = useState(0);
  const q = urlQuery.trim();
  const search = useSearch(q, module || undefined, page);
  const data = search.data;

  // Keep the address in step with what is typed, a moment after typing stops.
  useEffect(() => {
    const t = setTimeout(() => {
      if (text.trim() !== urlQuery.trim()) {
        setPage(0);
        router.replace(text.trim() ? `${pathname}?q=${encodeURIComponent(text.trim())}` : pathname);
      }
    }, 300);
    return () => clearTimeout(t);
  }, [text, urlQuery, pathname, router]);

  return (
    <>
      <PageHeader
        eyebrow="Search"
        title="Find anything"
        description="Looks through your articles, journal, books, notes, quotes, links, projects, experiences, goals and reflections. Only you can see the results."
      />
      <div className="relative mb-6 max-w-xl space-y-1.5">
        <Label htmlFor="search-box">Search</Label>
        <Search className="pointer-events-none absolute top-[2.35rem] left-3 size-4 text-muted-foreground" aria-hidden />
        <Input
          id="search-box"
          type="search"
          value={text}
          onChange={(e) => setText(e.target.value)}
          className="h-11 pl-9"
          placeholder="Try a word, or two words that belong together"
          autoComplete="off"
          autoFocus
        />
      </div>

      <div role="tablist" aria-label="Part of LIFELAB" className="mb-8 flex gap-1 overflow-x-auto rounded-xl bg-sand/70 p-1 sm:w-fit">
        {MODULES.map((m) => (
          <button
            key={m.label}
            role="tab"
            type="button"
            aria-selected={module === m.value}
            onClick={() => {
              setModule(m.value);
              setPage(0);
            }}
            className={`rounded-lg px-3.5 py-1.5 text-sm font-medium whitespace-nowrap transition ${module === m.value ? "bg-card shadow-soft" : "text-muted-foreground hover:text-foreground"}`}
          >
            {m.label}
          </button>
        ))}
      </div>

      {q.length < MIN_QUERY ? (
        <EmptyState icon={<Search />} title="What are you looking for?" description={`Type at least ${MIN_QUERY} characters. Every word you type has to appear, in any order.`} />
      ) : !data ? (
        search.isError ? <FormAlert>Could not search. Please try again.</FormAlert> : <Skeleton className="h-32 rounded-3xl" aria-busy="true" aria-label="Searching" />
      ) : data.items.length === 0 ? (
        <EmptyState icon={<Search />} title="Nothing found" description={`Nothing of yours contains “${q}”. Try fewer or shorter words${module ? ", or search everything" : ""}.`} />
      ) : (
        <div className={search.isPlaceholderData ? "opacity-60 transition-opacity" : "transition-opacity"}>
          <p role="status" className="mb-4 text-sm text-muted-foreground">
            {plural(data.totalItems, "result")} for “{q}”
          </p>
          <ul className="space-y-3">{data.items.map((h) => <Hit key={`${h.kind}-${h.id}`} hit={h} query={q} />)}</ul>
          <Pager page={page} totalPages={data.totalPages} onPage={setPage} label="Search pages" />
        </div>
      )}
    </>
  );
}
