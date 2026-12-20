"use client";

import { Route } from "lucide-react";
import Link from "next/link";
import { EmptyState } from "@/components/common/empty-state";
import { buttonVariants } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { formatDay } from "../format";
import { useTimeline } from "../hooks";
import { MOMENT_KIND_LABEL, momentHref } from "../types";
import { MomentIcon } from "./moment-icon";

/** Dashboard card: the latest milestones across every module, or an honest invitation to start the timeline. */
export function RecentMoments() {
  const { data, isPending } = useTimeline({ page: 0, size: 4 });

  return (
    <Card className="rounded-3xl shadow-soft">
      <CardHeader>
        <CardTitle className="font-heading text-xl">Activity timeline</CardTitle>
      </CardHeader>
      <CardContent>
        {isPending ? (
          <Skeleton className="h-28 rounded-2xl" />
        ) : data && data.items.length > 0 ? (
          <>
            <ul className="space-y-3">
              {data.items.map((m) => {
                const href = momentHref(m);
                return (
                  <li key={`${m.kind}-${m.id}`} className="flex items-center gap-3">
                    <MomentIcon kind={m.kind} className="size-8" />
                    <div className="min-w-0 flex-1">
                      {href ? (
                        <Link href={href} className="block truncate text-sm font-medium hover:text-terracotta">
                          {m.title}
                        </Link>
                      ) : (
                        <p className="truncate text-sm font-medium">{m.title}</p>
                      )}
                      <p className="truncate text-xs text-muted-foreground">
                        {MOMENT_KIND_LABEL[m.kind]} · {formatDay(m.date)}
                      </p>
                    </div>
                  </li>
                );
              })}
            </ul>
            <Link href="/journey" className={cn(buttonVariants({ variant: "secondary" }), "mt-4 h-9 px-4")}>
              Open timeline
            </Link>
          </>
        ) : (
          <EmptyState
            icon={<Route />}
            title="Nothing here yet"
            description="Meaningful moments will gather on your journey."
            action={
              <Link href="/journey" className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
                Open
              </Link>
            }
          />
        )}
      </CardContent>
    </Card>
  );
}
