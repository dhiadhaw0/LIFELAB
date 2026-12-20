"use client";

import { Users } from "lucide-react";
import Link from "next/link";
import { EmptyState } from "@/components/common/empty-state";
import { buttonVariants } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { plural, timeAgo } from "../format";
import { useFeed, useUnreadCount } from "../hooks";
import { CONTENT_LABEL, contentHref } from "../types";

/** Dashboard card: the latest from the people you follow, and whether anything new is waiting. */
export function CommunityCard() {
  const feed = useFeed(0);
  const unread = useUnreadCount().data ?? 0;
  const items = feed.data?.items.slice(0, 3) ?? [];

  return (
    <Card className="rounded-3xl shadow-soft">
      <CardHeader>
        <CardTitle className="font-heading text-xl">From your community</CardTitle>
      </CardHeader>
      <CardContent>
        {feed.isPending ? (
          <Skeleton className="h-28 rounded-2xl" />
        ) : items.length > 0 ? (
          <>
            <ul className="space-y-3">
              {items.map((c) => (
                <li key={`${c.type}-${c.id}`} className="min-w-0">
                  <Link href={contentHref(c.type, c.id)} className="block truncate text-sm font-medium hover:text-terracotta">
                    {c.title}
                  </Link>
                  <p className="truncate text-xs text-muted-foreground">
                    {CONTENT_LABEL[c.type]} · {c.author?.displayName ?? "Former member"} · {timeAgo(c.at)}
                  </p>
                </li>
              ))}
            </ul>
            <div className="mt-4 flex flex-wrap items-center gap-3">
              <Link href="/connect" className={cn(buttonVariants({ variant: "secondary" }), "h-9 px-4")}>
                Open your feed
              </Link>
              {unread > 0 && (
                <Link href="/connect/notifications" className="text-sm font-medium text-terracotta underline-offset-4 hover:underline">
                  {plural(unread, "new notification")}
                </Link>
              )}
            </div>
          </>
        ) : (
          <EmptyState
            icon={<Users />}
            title="Nothing from others yet"
            description="Follow people to see what they share."
            action={
              <Link href="/connect/people" className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
                Find people
              </Link>
            }
          />
        )}
      </CardContent>
    </Card>
  );
}
