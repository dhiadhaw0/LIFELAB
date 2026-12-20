"use client";

import { Hammer } from "lucide-react";
import Link from "next/link";
import { EmptyState } from "@/components/common/empty-state";
import { ProgressBar } from "@/components/common/progress-bar";
import { buttonVariants } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { stepProgress } from "../format";
import { useProjects } from "../hooks";
import { ProjectCover } from "./project-cover";

/** Dashboard card: the projects in progress, or an honest invitation to start one. */
export function CurrentProjects() {
  const { data, isPending } = useProjects({ status: "IN_PROGRESS", sort: "updated", dir: "desc", page: 0, size: 3 });

  return (
    <Card className="rounded-3xl shadow-soft">
      <CardHeader>
        <CardTitle className="font-heading text-xl">Current projects</CardTitle>
      </CardHeader>
      <CardContent>
        {isPending ? (
          <Skeleton className="h-28 rounded-2xl" />
        ) : data && data.items.length > 0 ? (
          <>
            <ul className="space-y-4">
              {data.items.map((p) => (
                <li key={p.id} className="flex items-center gap-3">
                  <ProjectCover url={p.coverUrl} title={p.title} className="w-14 shrink-0 rounded-lg" />
                  <div className="min-w-0 flex-1 space-y-1">
                    <Link href={`/create/${p.id}`} className="block truncate font-medium hover:text-terracotta">
                      {p.title}
                    </Link>
                    <ProgressBar percent={p.progressPercent} label={`Progress on ${p.title}`} />
                    <p className="text-xs text-muted-foreground">
                      {p.progressPercent}% · {stepProgress(p.stepsDone, p.stepCount)}
                    </p>
                  </div>
                </li>
              ))}
            </ul>
            <Link href="/create" className={cn(buttonVariants({ variant: "secondary" }), "mt-4 h-9 px-4")}>
              Open workshop
            </Link>
          </>
        ) : (
          <EmptyState
            icon={<Hammer />}
            title="Nothing here yet"
            description="Start a creative project and it will live here."
            action={
              <Link href="/create" className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
                Open
              </Link>
            }
          />
        )}
      </CardContent>
    </Card>
  );
}
