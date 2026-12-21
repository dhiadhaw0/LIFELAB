"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import Link from "next/link";
import { useState } from "react";
import { useForm, useWatch } from "react-hook-form";
import { ConfirmButton } from "@/components/common/confirm-button";
import { FormAlert } from "@/components/common/form-alert";
import { UserAvatar } from "@/components/common/user-avatar";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { Textarea } from "@/components/ui/textarea";
import { isApiError } from "@/lib/api/errors";
import { timeAgo } from "../format";
import { useComments, useConnectMutations } from "../hooks";
import { COMMENT_MAX, commentSchema, type CommentValues } from "../schemas";
import { profileHref, type CommentItem, type ContentType } from "../types";
import { Pager } from "./pager";
import { ReportButton } from "./report-button";

function Comment({ comment, signedIn }: { comment: CommentItem; signedIn: boolean }) {
  const { deleteComment } = useConnectMutations();
  const author = comment.author;
  return (
    <li className="flex gap-3">
      <UserAvatar name={author?.displayName ?? "?"} src={author?.avatarUrl} size="sm" />
      <div className="min-w-0 flex-1 space-y-1">
        <p className="flex flex-wrap items-baseline gap-x-2 text-sm">
          {author?.profilePublic ? (
            <Link href={profileHref(author.id)} className="font-medium hover:text-terracotta">
              {author.displayName}
            </Link>
          ) : (
            <span className="font-medium">{author?.displayName ?? "Former member"}</span>
          )}
          <time dateTime={comment.createdAt} className="text-xs text-muted-foreground">
            {timeAgo(comment.createdAt)}
          </time>
        </p>
        {/* Plain text on purpose: React escapes it, and line breaks are kept. */}
        <p dir="auto" className="max-w-prose text-sm break-words whitespace-pre-line">{comment.body}</p>
        {deleteComment.isError && <FormAlert>Could not remove this comment. Please try again.</FormAlert>}
        {signedIn && (
          <div className="flex flex-wrap items-center gap-1">
            {comment.canDelete && (
              <ConfirmButton size="sm" label="Delete" confirmLabel="Yes, delete this comment" disabled={deleteComment.isPending} onConfirm={() => deleteComment.mutate(comment.id)} />
            )}
            {!comment.mine && <ReportButton targetType="COMMENT" targetId={comment.id} subject="this comment" />}
          </div>
        )}
      </div>
    </li>
  );
}

function CommentForm({ type, id }: { type: ContentType; id: string }) {
  const { comment } = useConnectMutations();
  const [serverError, setServerError] = useState<string | null>(null);
  const {
    register,
    handleSubmit,
    reset,
    control,
    formState: { errors },
  } = useForm<CommentValues>({ resolver: zodResolver(commentSchema), defaultValues: { body: "" } });
  const length = (useWatch({ control, name: "body" }) ?? "").length;

  function onSubmit(v: CommentValues) {
    setServerError(null);
    comment.mutate(
      { type, id, body: v.body },
      {
        onSuccess: () => reset({ body: "" }),
        onError: (e) => setServerError(isApiError(e) ? e.message : "Could not post your comment."),
      },
    );
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-2">
      {serverError && <FormAlert>{serverError}</FormAlert>}
      <Label htmlFor="comment-body">Add a comment</Label>
      <Textarea id="comment-body" rows={3} aria-invalid={errors.body ? true : undefined} aria-describedby="comment-count" placeholder="Be kind. Say something useful." {...register("body")} />
      <div className="flex items-center justify-between gap-3">
        <p id="comment-count" className={`text-xs ${errors.body ? "font-medium text-destructive" : "text-muted-foreground"}`}>
          {errors.body?.message ?? `${length}/${COMMENT_MAX}`}
        </p>
        <Button type="submit" disabled={comment.isPending}>
          {comment.isPending ? "Posting…" : "Post comment"}
        </Button>
      </div>
    </form>
  );
}

/** The discussion under a public article or experience. Anyone may read it; signed-in readers may join. */
export function CommentsSection({ type, id, signedIn, next }: { type: ContentType; id: string; signedIn: boolean; next: string }) {
  const [page, setPage] = useState(0);
  const comments = useComments(type, id, page);
  const data = comments.data;

  return (
    <section id="comments" aria-labelledby="comments-h" className="space-y-6">
      <h2 id="comments-h" className="font-heading text-2xl font-semibold">
        Comments{data ? ` (${data.totalItems})` : ""}
      </h2>
      {!data ? (
        comments.isError ? (
        <FormAlert>Could not load the comments.</FormAlert>
        ) : (
        <Skeleton className="h-20 rounded-2xl" />
        )
      ) : data.items.length === 0 ? (
        <p className="text-sm text-muted-foreground">No comments yet. Be the first to say something.</p>
      ) : (
        <>
          <ul className="space-y-5">{data.items.map((c) => <Comment key={c.id} comment={c} signedIn={signedIn} />)}</ul>
          <Pager page={page} totalPages={data.totalPages} onPage={setPage} label="Comments pages" />
        </>
      )}
      {signedIn ? (
        <CommentForm type={type} id={id} />
      ) : (
        <p className="text-sm text-muted-foreground">
          <Link href={`/login?next=${encodeURIComponent(next)}`} className="text-terracotta underline-offset-4 hover:underline">
            Log in
          </Link>{" "}
          to join the conversation.
        </p>
      )}
    </section>
  );
}
