"use client";

import { FileQuestion } from "lucide-react";
import Link from "next/link";
import { EmptyState } from "@/components/common/empty-state";
import { buttonVariants } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { isApiError } from "@/lib/api/errors";
import { cn } from "@/lib/utils";
import { usePost } from "../hooks";
import { PostEditor } from "./post-editor";

export function PostEditorPage({ id }: { id: string }) {
  const { data: post, error, isPending, refetch } = usePost(id);

  if (isPending) {
    return (
      <div className="mx-auto max-w-3xl space-y-5" aria-busy="true" aria-label="Loading post">
        <Skeleton className="h-10 w-2/3" />
        <Skeleton className="h-6 w-1/3" />
        <Skeleton className="h-72 w-full rounded-3xl" />
      </div>
    );
  }

  if (error || !post || !post.mine) {
    const notFound = !post?.mine || (isApiError(error) && error.status === 404);
    return (
      <div className="mx-auto max-w-lg py-16">
        <EmptyState
          icon={<FileQuestion />}
          title={notFound ? "We cannot find that post" : "Something went wrong"}
          description={notFound ? "It may have been deleted, or it belongs to someone else." : "Check your connection and try again."}
          action={
            notFound ? (
              <Link href="/write" className={cn(buttonVariants({ variant: "secondary" }), "mt-1")}>
                Back to your writing
              </Link>
            ) : (
              <button className={cn(buttonVariants({ variant: "secondary" }), "mt-1")} onClick={() => refetch()}>
                Try again
              </button>
            )
          }
        />
      </div>
    );
  }

  // Keyed by id so opening another post always starts from that post's state.
  return <PostEditor key={post.id} post={post} />;
}
