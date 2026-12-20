"use client";

import { Newspaper } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { buttonVariants } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { useFeed } from "../hooks";
import { ContentList } from "./content-card";
import { Pager } from "./pager";

export function FeedPage() {
  const [page, setPage] = useState(0);
  const feed = useFeed(page);
  const data = feed.data;

  return (
    <>
      <PageHeader
        eyebrow="Connect"
        title="Feed"
        description="What the people you follow have shared lately: their published articles and public experiences, newest first."
      />
      {!data ? (
        feed.isError ? (
        <FormAlert>Could not load your feed. {feed.error instanceof Error ? feed.error.message : ""}</FormAlert>
        ) : (
        <div className="space-y-4">
          <Skeleton className="h-32 rounded-3xl" />
          <Skeleton className="h-32 rounded-3xl" />
        </div>
        )
      ) : data.items.length === 0 ? (
        <EmptyState
          icon={<Newspaper />}
          title="Your feed is quiet"
          description="Follow people to see their articles and experiences here. Only people who chose a public profile can be followed."
          action={
            <Link href="/connect/people" className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
              Find people
            </Link>
          }
        />
      ) : (
        <>
          <ContentList cards={data.items} />
          <Pager page={page} totalPages={data.totalPages} onPage={setPage} label="Feed pages" />
        </>
      )}
    </>
  );
}
