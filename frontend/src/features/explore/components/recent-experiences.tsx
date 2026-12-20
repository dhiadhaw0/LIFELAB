"use client";

import { Compass } from "lucide-react";
import Link from "next/link";
import { EmptyState } from "@/components/common/empty-state";
import { buttonVariants } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { whenLabel } from "../format";
import { useExperiences } from "../hooks";
import { ExperienceCover } from "./experience-cover";

/** Dashboard card: the latest experiences, or an honest invitation to add one. */
export function RecentExperiences() {
  const { data, isPending } = useExperiences({ sort: "updated", dir: "desc", page: 0, size: 3 });

  return (
    <Card className="rounded-3xl shadow-soft">
      <CardHeader>
        <CardTitle className="font-heading text-xl">Recent experiences</CardTitle>
      </CardHeader>
      <CardContent>
        {isPending ? (
          <Skeleton className="h-28 rounded-2xl" />
        ) : data && data.items.length > 0 ? (
          <>
            <ul className="space-y-4">
              {data.items.map((e) => (
                <li key={e.id} className="flex items-center gap-3">
                  <ExperienceCover url={e.coverUrl} title={e.title} className="w-14 shrink-0 rounded-lg" />
                  <div className="min-w-0 flex-1">
                    <Link href={`/explore/${e.id}`} className="block truncate font-medium hover:text-terracotta">
                      {e.title}
                    </Link>
                    <p className="truncate text-xs text-muted-foreground">
                      {[e.location, whenLabel(e.status, e.startDate, e.endDate)].filter(Boolean).join(" · ") || "No details yet"}
                    </p>
                  </div>
                </li>
              ))}
            </ul>
            <Link href="/explore" className={cn(buttonVariants({ variant: "secondary" }), "mt-4 h-9 px-4")}>
              Open journal
            </Link>
          </>
        ) : (
          <EmptyState
            icon={<Compass />}
            title="Nothing here yet"
            description="Document a place or experience."
            action={
              <Link href="/explore" className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
                Open
              </Link>
            }
          />
        )}
      </CardContent>
    </Card>
  );
}
