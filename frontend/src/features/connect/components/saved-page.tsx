"use client";

import { Bookmark } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { Button, buttonVariants } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { useBookmarks, useConnectMutations } from "../hooks";
import { CONTENT_LABEL, type BookmarkEntry } from "../types";
import { ContentCardView } from "./content-card";
import { Pager } from "./pager";

function Unavailable({ entry }: { entry: BookmarkEntry }) {
  const { unbookmark } = useConnectMutations();
  return (
    <li className="flex flex-wrap items-center justify-between gap-3 rounded-3xl border border-dashed border-border bg-card/60 p-4">
      <p className="text-sm text-muted-foreground">
        This {CONTENT_LABEL[entry.type].toLowerCase()} is no longer public. You can remove it from your saved items.
      </p>
      <Button type="button" size="sm" variant="secondary" disabled={unbookmark.isPending} onClick={() => unbookmark.mutate({ type: entry.type, id: entry.id })}>
        Remove
      </Button>
    </li>
  );
}

export function SavedPage() {
  const [page, setPage] = useState(0);
  const saved = useBookmarks(page);
  const data = saved.data;

  return (
    <>
      <PageHeader eyebrow="Connect" title="Saved" description="Articles and experiences you kept for later. Only you can see this list." />
      {!data ? (
        saved.isError ? (
        <FormAlert>Could not load your saved items.</FormAlert>
        ) : (
        <Skeleton className="h-32 rounded-3xl" />
        )
      ) : data.items.length === 0 ? (
        <EmptyState
          icon={<Bookmark />}
          title="Nothing saved yet"
          description="Use Save under an article or experience to keep it here."
          action={
            <Link href="/connect" className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
              Open your feed
            </Link>
          }
        />
      ) : (
        <>
          <ul className="space-y-4">
            {data.items.map((e) => (e.card ? <ContentCardView key={`${e.type}-${e.id}`} card={e.card} /> : <Unavailable key={`${e.type}-${e.id}`} entry={e} />))}
          </ul>
          <Pager page={page} totalPages={data.totalPages} onPage={setPage} label="Saved pages" />
        </>
      )}
    </>
  );
}
