"use client";

import { PenLine } from "lucide-react";
import Link from "next/link";
import { EmptyState } from "@/components/common/empty-state";
import { buttonVariants } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { usePosts } from "../hooks";
import { StatusBadge } from "./status-badge";

const date = new Intl.DateTimeFormat("en", { day: "numeric", month: "short" });

/** Dashboard card: the last few things you wrote, or an honest invitation to start. */
export function RecentPosts() {
  const { data, isPending } = usePosts({ kind: "ARTICLE", sort: "updated", dir: "desc", page: 0, size: 3 });

  return (
    <Card className="rounded-3xl shadow-soft">
      <CardHeader>
        <CardTitle className="font-heading text-xl">Recent articles</CardTitle>
      </CardHeader>
      <CardContent>
        {isPending ? (
          <Skeleton className="h-28 rounded-2xl" />
        ) : data && data.items.length > 0 ? (
          <>
            <ul className="divide-y divide-border">
              {data.items.map((p) => (
                <li key={p.id} className="flex items-center gap-3 py-3 first:pt-0">
                  <div className="min-w-0 flex-1">
                    <Link href={`/write/${p.id}`} className="block truncate font-medium hover:text-terracotta">
                      {p.title || "Untitled"}
                    </Link>
                    <p className="text-xs text-muted-foreground">Edited {date.format(new Date(p.updatedAt))}</p>
                  </div>
                  <StatusBadge status={p.status} />
                </li>
              ))}
            </ul>
            <Link href="/write" className={cn(buttonVariants({ variant: "secondary" }), "mt-4 h-9 px-4")}>
              All writing
            </Link>
          </>
        ) : (
          <EmptyState
            icon={<PenLine />}
            title="Nothing here yet"
            description="Your latest writing will appear here."
            action={
              <Link href="/write" className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
                Open
              </Link>
            }
          />
        )}
      </CardContent>
    </Card>
  );
}
