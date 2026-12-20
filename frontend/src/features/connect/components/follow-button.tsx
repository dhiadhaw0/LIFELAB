"use client";

import { UserCheck, UserPlus } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useConnectMutations } from "../hooks";

/** Follow or unfollow someone with a public profile. The list or profile it sits in refreshes itself. */
export function FollowButton({ userId, name, following }: { userId: string; name: string; following: boolean }) {
  const { follow, unfollow } = useConnectMutations();
  const busy = follow.isPending || unfollow.isPending;
  const failed = follow.isError || unfollow.isError;
  return (
    <span className="inline-flex flex-col items-end gap-1">
      <Button
        type="button"
        size="sm"
        variant={following ? "secondary" : "default"}
        disabled={busy}
        aria-label={following ? `Unfollow ${name}` : `Follow ${name}`}
        onClick={() => (following ? unfollow.mutate(userId) : follow.mutate(userId))}
      >
        {following ? <UserCheck aria-hidden /> : <UserPlus aria-hidden />}
        {following ? "Following" : "Follow"}
      </Button>
      {failed && (
        <span role="alert" className="text-xs text-destructive">
          Could not update. Try again.
        </span>
      )}
    </span>
  );
}
