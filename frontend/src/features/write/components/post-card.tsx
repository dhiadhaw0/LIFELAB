"use client";

import { Clock } from "lucide-react";
import Link from "next/link";
import { ConfirmButton } from "@/components/common/confirm-button";
import type { PostSummary } from "../types";
import { KindBadge, StatusBadge } from "./status-badge";

const date = new Intl.DateTimeFormat("en", { day: "numeric", month: "short", year: "numeric" });

export function PostCard({
  post,
  onTag,
  onDelete,
  deleting,
}: {
  post: PostSummary;
  onTag?: (tag: string) => void;
  onDelete?: (id: string) => void;
  deleting?: boolean;
}) {
  return (
    <li className="group relative flex gap-4 rounded-3xl bg-card p-4 shadow-soft ring-1 ring-border transition focus-within:ring-2 focus-within:ring-ring hover:ring-terracotta/40 sm:p-5">
      <div className="min-w-0 flex-1 space-y-2">
        <div className="flex flex-wrap items-center gap-2">
          <KindBadge kind={post.kind} />
          <StatusBadge status={post.status} />
          {post.category && <span className="text-xs text-muted-foreground">{post.category.name}</span>}
        </div>
        <h3 dir="auto" className="font-heading text-xl leading-snug font-semibold">
          {/* The whole card is clickable through this link's pseudo-element; tags and delete sit above it. */}
          <Link href={`/write/${post.id}`} className="after:absolute after:inset-0 after:rounded-3xl focus-visible:outline-none">
            {post.title || "Untitled"}
          </Link>
        </h3>
        {post.excerpt && <p dir="auto" className="line-clamp-2 text-sm text-muted-foreground">{post.excerpt}</p>}
        <div className="flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-muted-foreground">
          <span>Edited {date.format(new Date(post.updatedAt))}</span>
          {post.wordCount > 0 && (
            <span className="inline-flex items-center gap-1">
              <Clock className="size-3" aria-hidden /> {post.readingMinutes} min read · {post.wordCount.toLocaleString("en")} words
            </span>
          )}
        </div>
        {(post.tags.length > 0 || onDelete) && (
          <div className="relative z-10 flex flex-wrap items-center gap-1.5 pt-1">
            {post.tags.map((t) => (
              <button
                key={t}
                type="button"
                onClick={() => onTag?.(t)}
                className="rounded-full bg-sand px-2.5 py-0.5 text-xs text-muted-foreground hover:text-foreground focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none"
                aria-label={`Filter by tag ${t}`}
              >
                #{t}
              </button>
            ))}
            {onDelete && (
              <span className="ml-auto">
                <ConfirmButton label="Delete" size="sm" disabled={deleting} onConfirm={() => onDelete(post.id)} />
              </span>
            )}
          </div>
        )}
      </div>
      {post.coverUrl && (
        // eslint-disable-next-line @next/next/no-img-element -- same-origin, access-controlled file
        <img src={post.coverUrl} alt="" className="hidden size-24 shrink-0 rounded-2xl object-cover sm:block" />
      )}
    </li>
  );
}
