"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useUnreadCount } from "../hooks";

const TABS = [
  { href: "/connect", label: "Feed", match: (p: string) => p === "/connect" },
  { href: "/connect/people", label: "People", match: (p: string) => p.startsWith("/connect/people") },
  { href: "/connect/saved", label: "Saved", match: (p: string) => p.startsWith("/connect/saved") },
  { href: "/connect/notifications", label: "Notifications", match: (p: string) => p.startsWith("/connect/notifications") },
];

/** Sub-navigation of Connect. Route-based, so every view has its own address and back button. */
export function ConnectNav() {
  const pathname = usePathname();
  const unread = useUnreadCount().data ?? 0;
  return (
    <nav aria-label="Connect sections" className="mb-8 flex gap-1 overflow-x-auto rounded-xl bg-sand/70 p-1 sm:w-fit">
      {TABS.map((t) => {
        const active = t.match(pathname);
        return (
          <Link
            key={t.href}
            href={t.href}
            aria-current={active ? "page" : undefined}
            className={`flex flex-1 items-center justify-center gap-2 rounded-lg px-4 py-1.5 text-center text-sm font-medium whitespace-nowrap transition sm:flex-none ${
              active ? "bg-card shadow-soft" : "text-muted-foreground hover:text-foreground"
            }`}
          >
            {t.label}
            {t.href === "/connect/notifications" && unread > 0 && (
              <span className="rounded-full bg-terracotta px-1.5 text-xs leading-5 font-semibold text-white">
                {unread > 99 ? "99+" : unread}
                <span className="sr-only"> unread</span>
              </span>
            )}
          </Link>
        );
      })}
    </nav>
  );
}
