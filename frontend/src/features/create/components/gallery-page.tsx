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
import { formatDay } from "../format";
import { useGallery } from "../hooks";

const PAGE_SIZE = 24;

/** Every photo from every project, newest first. Each links back to its project. */
export function GalleryPage() {
  const [finalOnly, setFinalOnly] = useState(false);
  const [page, setPage] = useState(0);
  const gallery = useGallery({ finalOnly: finalOnly || undefined, page, size: PAGE_SIZE });
  const data = gallery.data;

  return (
    <>
      <PageHeader eyebrow="Create" title="Gallery" description="Every photo from your projects in one place." />

      <label className="mb-6 flex items-center gap-2 text-sm">
        <input
          type="checkbox"
          checked={finalOnly}
          onChange={(e) => {
            setFinalOnly(e.target.checked);
            setPage(0);
          }}
          className="size-4 accent-terracotta"
        />
        Only finished pieces
      </label>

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
          title={finalOnly ? "No finished pieces yet" : "No photos yet"}
          description={
            finalOnly ? "Mark a photo as the finished piece from its project." : "Add photos to a project and they will gather here."
          }
          action={
            finalOnly ? undefined : (
              <Link href="/create" className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
                Open your workshop
              </Link>
            )
          }
        />
      )}

      {data && data.items.length > 0 && (
        <div className={gallery.isPlaceholderData ? "opacity-60 transition-opacity" : "transition-opacity"}>
          <ul className="grid gap-4 sm:grid-cols-3 lg:grid-cols-4" aria-label="Photos">
            {data.items.map((item) => (
              <li key={item.id} className="group">
                <Link href={`/create/${item.projectId}`} className="block space-y-1.5 focus-visible:outline-none">
                  {/* eslint-disable-next-line @next/next/no-img-element -- same-origin, access-controlled file; next/image would bypass the API proxy */}
                  <img
                    src={item.url}
                    alt={item.caption ?? `Photo from ${item.projectTitle}`}
                    className="aspect-[4/3] w-full rounded-2xl object-cover shadow-soft ring-1 ring-border transition group-hover:ring-terracotta/50 group-focus-visible:ring-2 group-focus-visible:ring-ring"
                  />
                  <span className="block truncate text-sm font-medium">{item.projectTitle}</span>
                  <span className="block truncate text-xs text-muted-foreground">
                    {item.finalPhoto && <span className="mr-2 font-medium text-terracotta">Finished piece</span>}
                    {item.caption ?? formatDay(item.createdAt.slice(0, 10))}
                  </span>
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
