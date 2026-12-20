"use client";

import { BookOpen } from "lucide-react";
import Link from "next/link";
import { EmptyState } from "@/components/common/empty-state";
import { buttonVariants } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { useBooks } from "../hooks";
import { BookCover } from "./book-cover";
import { ProgressBar } from "./progress-bar";

/** Dashboard card: the books in progress, or an honest invitation to add one. */
export function CurrentlyReading() {
  const { data, isPending } = useBooks({ status: "READING", sort: "updated", dir: "desc", page: 0, size: 3 });

  return (
    <Card className="rounded-3xl shadow-soft">
      <CardHeader>
        <CardTitle className="font-heading text-xl">Currently reading</CardTitle>
      </CardHeader>
      <CardContent>
        {isPending ? (
          <Skeleton className="h-28 rounded-2xl" />
        ) : data && data.items.length > 0 ? (
          <>
            <ul className="space-y-4">
              {data.items.map((b) => (
                <li key={b.id} className="flex items-center gap-3">
                  <BookCover url={b.coverUrl} title={b.title} className="w-10 shrink-0" />
                  <div className="min-w-0 flex-1 space-y-1">
                    <Link href={`/read/${b.id}`} className="block truncate font-medium hover:text-terracotta">
                      {b.title}
                    </Link>
                    <ProgressBar percent={b.progressPercent} label={`Progress in ${b.title}`} />
                    <p className="text-xs text-muted-foreground">
                      {b.progressPercent !== undefined ? `${b.progressPercent}% · ` : ""}page {b.currentPage}
                    </p>
                  </div>
                </li>
              ))}
            </ul>
            <Link href="/read" className={cn(buttonVariants({ variant: "secondary" }), "mt-4 h-9 px-4")}>
              Open library
            </Link>
          </>
        ) : (
          <EmptyState
            icon={<BookOpen />}
            title="Nothing here yet"
            description="Add a book to follow your reading progress."
            action={
              <Link href="/read" className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
                Open
              </Link>
            }
          />
        )}
      </CardContent>
    </Card>
  );
}
