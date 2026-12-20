"use client";

import { Bookmark, Heart, MessageCircle } from "lucide-react";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import { useConnectMutations } from "../hooks";
import { type ContentType, type Engagement } from "../types";

/**
 * Like, save and the comment count of one public item. Signed out, the counts stay visible and the actions become
 * an invitation to log in (the reader's next page is remembered).
 */
export function EngagementBar({
  type,
  id,
  engagement,
  signedIn,
  commentsHref,
  next,
}: {
  type: ContentType;
  id: string;
  engagement: Engagement;
  signedIn: boolean;
  /** Where the comment count leads, when comments are on another page. */
  commentsHref?: string;
  /** The path to come back to after logging in. */
  next?: string;
}) {
  const { like, unlike, bookmark, unbookmark } = useConnectMutations();
  const busy = like.isPending || unlike.isPending || bookmark.isPending || unbookmark.isPending;
  const failed = like.isError || unlike.isError || bookmark.isError || unbookmark.isError;

  const comments = (
    <>
      <MessageCircle className="size-4" aria-hidden />
      <span>{engagement.comments}</span>
      <span className="sr-only">{engagement.comments === 1 ? "comment" : "comments"}</span>
    </>
  );
  const chip = "inline-flex items-center gap-1.5 text-sm text-muted-foreground";

  return (
    <div className="flex flex-wrap items-center gap-1.5">
      {signedIn ? (
        <>
          <Button
            type="button"
            size="sm"
            variant="ghost"
            aria-pressed={engagement.liked}
            aria-label={`Like (${engagement.likes})`}
            disabled={busy}
            onClick={() => (engagement.liked ? unlike : like).mutate({ type, id })}
            className={cn(engagement.liked && "text-terracotta")}
          >
            <Heart className={cn(engagement.liked && "fill-current")} aria-hidden />
            <span aria-hidden>{engagement.likes}</span>
          </Button>
          <Button
            type="button"
            size="sm"
            variant="ghost"
            aria-pressed={engagement.bookmarked}
            aria-label="Save"
            disabled={busy}
            onClick={() => (engagement.bookmarked ? unbookmark : bookmark).mutate({ type, id })}
            className={cn(engagement.bookmarked && "text-terracotta")}
          >
            <Bookmark className={cn(engagement.bookmarked && "fill-current")} aria-hidden />
            <span aria-hidden>{engagement.bookmarked ? "Saved" : "Save"}</span>
          </Button>
        </>
      ) : (
        <span className={chip}>
          <Heart className="size-4" aria-hidden />
          <span>{engagement.likes}</span>
          <span className="sr-only">{engagement.likes === 1 ? "like" : "likes"}</span>
        </span>
      )}
      {commentsHref ? (
        <Link href={commentsHref} className={cn(chip, "rounded-lg px-2 py-1 hover:text-foreground")}>
          {comments}
        </Link>
      ) : (
        <span className={cn(chip, "px-2")}>{comments}</span>
      )}
      {!signedIn && (
        <Link href={`/login${next ? `?next=${encodeURIComponent(next)}` : ""}`} className="text-sm text-terracotta underline-offset-4 hover:underline">
          Log in to like, save or comment
        </Link>
      )}
      {failed && (
        <span role="alert" className="text-xs text-destructive">
          Could not save that. Try again.
        </span>
      )}
    </div>
  );
}
