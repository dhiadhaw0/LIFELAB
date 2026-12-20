"use client";

import { ListChecks } from "lucide-react";
import Link from "next/link";
import { EmptyState } from "@/components/common/empty-state";
import { ProgressBar } from "@/components/common/progress-bar";
import { buttonVariants } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { useGoals } from "../hooks";

/** Dashboard card: the goals in focus, or an invitation to set one at your own pace. */
export function GoalsInFocus() {
  const { data, isPending } = useGoals({ status: "ACTIVE", page: 0, size: 3 });

  return (
    <Card className="rounded-3xl shadow-soft">
      <CardHeader>
        <CardTitle className="font-heading text-xl">Personal goals</CardTitle>
      </CardHeader>
      <CardContent>
        {isPending ? (
          <Skeleton className="h-28 rounded-2xl" />
        ) : data && data.items.length > 0 ? (
          <>
            <ul className="space-y-4">
              {data.items.map((g) => (
                <li key={g.id} className="space-y-1">
                  <Link href={`/grow/goals/${g.id}`} className="block truncate font-medium hover:text-terracotta">
                    {g.title}
                  </Link>
                  <ProgressBar percent={g.progressPercent} label={`Progress on ${g.title}`} />
                  <p className="text-xs text-muted-foreground">{g.progressPercent}%</p>
                </li>
              ))}
            </ul>
            <Link href="/grow" className={cn(buttonVariants({ variant: "secondary" }), "mt-4 h-9 px-4")}>
              Open Grow
            </Link>
          </>
        ) : (
          <EmptyState
            icon={<ListChecks />}
            title="Nothing here yet"
            description="Set a goal at your own pace."
            action={
              <Link href="/grow/goals" className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
                Open
              </Link>
            }
          />
        )}
      </CardContent>
    </Card>
  );
}
