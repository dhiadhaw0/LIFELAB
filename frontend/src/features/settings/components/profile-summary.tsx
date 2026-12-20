"use client";

import Link from "next/link";
import { UserAvatar } from "@/components/common/user-avatar";
import { buttonVariants } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { useSession } from "@/features/auth/hooks";
import { cn } from "@/lib/utils";

const memberSince = new Intl.DateTimeFormat("en", { month: "long", year: "numeric", timeZone: "UTC" });

/** Dashboard card: who you are in LIFELAB, with a way to edit it. */
export function ProfileSummary() {
  const { data: user } = useSession();
  if (!user) return <Skeleton className="h-40 rounded-3xl md:col-span-2" />;

  return (
    <Card className="rounded-3xl shadow-soft md:col-span-2" aria-label="Your profile">
      <CardContent className="flex flex-wrap items-center gap-5 sm:flex-nowrap">
        <UserAvatar name={user.displayName} src={user.avatarUrl} className="size-16 text-xl" />
        <div className="min-w-0 flex-1">
          <p className="font-heading text-2xl font-semibold">{user.displayName}</p>
          <p className="text-xs text-muted-foreground">Member since {memberSince.format(new Date(user.createdAt))}</p>
          <p className="mt-2 text-sm text-muted-foreground">
            {user.bio ?? "Add a short bio so this space feels like yours."}
          </p>
        </div>
        <Link href="/settings" className={cn(buttonVariants({ variant: "secondary" }), "h-9 px-4")}>
          Edit profile
        </Link>
      </CardContent>
    </Card>
  );
}
