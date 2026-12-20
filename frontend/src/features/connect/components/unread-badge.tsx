"use client";

import { useUnreadCount } from "../hooks";

/** A small count next to "Connect" in the menu while there is something new to read. */
export function UnreadBadge() {
  const count = useUnreadCount().data ?? 0;
  if (count <= 0) return null;
  return (
    <span className="ml-auto rounded-full bg-terracotta px-1.5 text-xs leading-5 font-semibold text-white">
      {count > 99 ? "99+" : count}
      <span className="sr-only"> unread notifications</span>
    </span>
  );
}
