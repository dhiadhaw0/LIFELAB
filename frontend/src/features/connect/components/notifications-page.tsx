"use client";

import { Bell, CheckCheck } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { UserAvatar } from "@/components/common/user-avatar";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { actorName, notificationAction, timeAgo } from "../format";
import { useConnectMutations, useNotifications } from "../hooks";
import { contentHref, profileHref, type NotificationItem } from "../types";
import { Pager } from "./pager";

/** Where a notification leads: the thing it is about, or the person who followed. */
function targetOf(n: NotificationItem): string | null {
  if (n.targetType && n.targetId) return `${contentHref(n.targetType, n.targetId)}${n.type === "COMMENTED" ? "#comments" : ""}`;
  if (n.type === "FOLLOWED" && n.actor?.profilePublic) return profileHref(n.actor.id);
  return null;
}

function Item({ n }: { n: NotificationItem }) {
  const { markRead } = useConnectMutations();
  const href = targetOf(n);
  const body = (
    <>
      <p className="text-sm">
        <span className="font-medium">{actorName(n)}</span> {notificationAction(n)}
      </p>
      {n.excerpt && <p className="mt-1 line-clamp-2 text-sm text-muted-foreground">“{n.excerpt}”</p>}
      <p className="mt-1 text-xs text-muted-foreground">
        <time dateTime={n.createdAt}>{timeAgo(n.createdAt)}</time>
      </p>
    </>
  );
  return (
    <li className={`flex gap-3 rounded-3xl p-4 ring-1 ring-border ${n.read ? "bg-card/60" : "bg-card shadow-soft"}`}>
      <UserAvatar name={n.actor?.displayName ?? "?"} src={n.actor?.avatarUrl} />
      <div className="min-w-0 flex-1">
        {href ? (
          <Link href={href} onClick={() => !n.read && markRead.mutate(n.id)} className="block">
            {body}
          </Link>
        ) : (
          body
        )}
      </div>
      {!n.read && (
        <Button type="button" size="sm" variant="ghost" disabled={markRead.isPending} onClick={() => markRead.mutate(n.id)}>
          Mark read<span className="sr-only"> from {actorName(n)}</span>
        </Button>
      )}
    </li>
  );
}

export function NotificationsPage() {
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [page, setPage] = useState(0);
  const list = useNotifications(unreadOnly, page);
  const { markAllRead } = useConnectMutations();
  const data = list.data;

  return (
    <>
      <PageHeader
        eyebrow="Connect"
        title="Notifications"
        description="New followers, likes and comments on what you have shared."
        action={
          <Button type="button" variant="secondary" disabled={markAllRead.isPending} onClick={() => markAllRead.mutate()}>
            <CheckCheck aria-hidden /> Mark all as read
          </Button>
        }
      />
      <label className="mb-6 flex w-fit items-center gap-2 text-sm">
        <input
          type="checkbox"
          checked={unreadOnly}
          onChange={(e) => {
            setUnreadOnly(e.target.checked);
            setPage(0);
          }}
          className="size-4 accent-[var(--color-terracotta)]"
        />
        Unread only
      </label>
      {!data ? (
        list.isError ? (
        <FormAlert>Could not load your notifications.</FormAlert>
        ) : (
        <Skeleton className="h-28 rounded-3xl" />
        )
      ) : data.items.length === 0 ? (
        <EmptyState
          icon={<Bell />}
          title={unreadOnly ? "Nothing unread" : "No notifications yet"}
          description={unreadOnly ? "You are all caught up." : "When someone follows you, likes or comments on what you published, you will see it here."}
        />
      ) : (
        <>
          <ul className="space-y-3">{data.items.map((n) => <Item key={n.id} n={n} />)}</ul>
          <Pager page={page} totalPages={data.totalPages} onPage={setPage} label="Notification pages" />
        </>
      )}
    </>
  );
}
