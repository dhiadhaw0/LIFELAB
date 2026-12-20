"use client";

import { ChevronLeft, ChevronRight, Images } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { Button, buttonVariants } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { useExploreGallery } from "../hooks";

const PAGE_SIZE = 24;

/** Every photo from every experience, newest first. Each links back to its experience. */
export function ExploreGalleryPage() {
  const [page, setPage] = useState(0);
  const gallery = useExploreGallery({ page, size: PAGE_SIZE });
  const data = gallery.data;

  return (
    <>
      <PageHeader eyebrow="Explore" title="Gallery" description="Every photo from your journal in one place." />

      {gallery.isPending && (
        <div className="grid gap-3 sm:grid-cols-3 lg:grid-cols-4" aria-busy="true" aria-label="Loading the gallery">
          <Skeleton className="aspect-[4/3] rounded-2xl" />
          <Skeleton className="aspect-[4/3] rounded-2xl" />
          <Skeleton className="aspect-[4/3] rounded-2xl" />
        </div>
      )}
      {gallery.isError && <FormAlert>Could not load the gallery. Please try again.</FormAlert>}

      {data && data.items.length === 0 && (
        <EmptyState
          icon={<Images />}
          title="No photos yet"
          description="Add photos to an experience and they will gather here."
          action={
            <Link href="/explore" className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
              Open your journal
            </Link>
          }
        />
      )}

      {data && data.items.length > 0 && (
        <div className={gallery.isPlaceholderData ? "opacity-60 transition-opacity" : "transition-opacity"}>
          <ul className="grid gap-4 sm:grid-cols-3 lg:grid-cols-4" aria-label="Photos">
            {data.items.map((item) => (
              <li key={item.id} className="group">
                <Link href={`/explore/${item.experienceId}`} className="block space-y-1.5 focus-visible:outline-none">
                  {/* eslint-disable-next-line @next/next/no-img-element -- same-origin, access-controlled file; next/image would bypass the API proxy */}
                  <img
                    src={item.url}
                    alt={item.caption ?? `Photo from ${item.experienceTitle}`}
                    className="aspect-[4/3] w-full rounded-2xl object-cover shadow-soft ring-1 ring-border transition group-hover:ring-terracotta/50 group-focus-visible:ring-2 group-focus-visible:ring-ring"
                  />
                  <span className="block truncate text-sm font-medium">{item.experienceTitle}</span>
                  <span className="block truncate text-xs text-muted-foreground">{item.caption ?? item.location}</span>
                </Link>
              </li>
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
