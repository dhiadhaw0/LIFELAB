"use client";

import { Lightbulb } from "lucide-react";
import Link from "next/link";
import { EmptyState } from "@/components/common/empty-state";
import { buttonVariants } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { dayNumber, standing } from "../format";
import { useChallenges, useIdeas } from "../hooks";

/** Dashboard card: the challenges going right now and the latest idea kept. */
export function InspireCard() {
  const challenges = useChallenges({ status: "ACTIVE", size: 3 });
  const ideas = useIdeas({ size: 1 });
  const going = challenges.data?.items ?? [];
  const latest = ideas.data?.items[0];

  return (
    <Card className="rounded-3xl shadow-soft">
      <CardHeader>
        <CardTitle className="font-heading text-xl">Inspiration</CardTitle>
      </CardHeader>
      <CardContent>
        {challenges.isPending || ideas.isPending ? (
          <Skeleton className="h-28 rounded-2xl" />
        ) : going.length > 0 || latest ? (
          <div className="space-y-4">
            {going.length > 0 && (
              <ul className="space-y-3" aria-label="Challenges going">
                {going.map((c) => {
                  const day = dayNumber(c.startDate);
                  return (
                    <li key={c.id} className="min-w-0">
                      <Link href={`/inspire/challenges/${c.id}`} className="block truncate text-sm font-medium hover:text-terracotta">
                        {c.title}
                      </Link>
                      <p className="text-xs text-muted-foreground">
                        {c.doneDays} of {c.totalDays} days · {standing({ ...c, todayNumber: day })}
                      </p>
                    </li>
                  );
                })}
              </ul>
            )}
            {latest && (
              <p className="text-sm text-muted-foreground">
                Latest idea: <Link href="/inspire" className="font-medium text-foreground hover:text-terracotta">{latest.title}</Link>
              </p>
            )}
            <Link href="/inspire" className={cn(buttonVariants({ variant: "secondary" }), "h-9 px-4")}>
              Open Inspire
            </Link>
          </div>
        ) : (
          <EmptyState
            icon={<Lightbulb />}
            title="Nothing kept yet"
            description="Keep an idea for later, or start a small challenge."
            action={
              <Link href="/inspire" className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
                Open Inspire
              </Link>
            }
          />
        )}
      </CardContent>
    </Card>
  );
}
