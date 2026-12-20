import type { NotificationItem } from "./types";

export { plural } from "@/lib/format";

const DATE = new Intl.DateTimeFormat("en", { day: "numeric", month: "short", year: "numeric" });
const MONTH = new Intl.DateTimeFormat("en", { month: "long", year: "numeric" });

/** "just now", "5 min ago", "3 h ago", "2 days ago", then a date. `now` is a parameter so tests need no clock. */
export function timeAgo(iso: string, now: number = Date.now()): string {
  const then = new Date(iso).getTime();
  const seconds = Math.max(0, Math.round((now - then) / 1000));
  if (seconds < 60) return "just now";
  const minutes = Math.floor(seconds / 60);
  if (minutes < 60) return `${minutes} min ago`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return `${hours} h ago`;
  const days = Math.floor(hours / 24);
  if (days < 7) return days === 1 ? "yesterday" : `${days} days ago`;
  return DATE.format(new Date(iso));
}

export function formatInstantDay(iso: string): string {
  return DATE.format(new Date(iso));
}

export function memberSince(iso: string): string {
  return MONTH.format(new Date(iso));
}

/** What happened, without the name of who did it ("started following you", "liked “On engines”"). */
export function notificationAction(n: Pick<NotificationItem, "type" | "title">): string {
  const what = n.title ? `“${n.title}”` : "your work";
  switch (n.type) {
    case "FOLLOWED":
      return "started following you";
    case "LIKED":
      return `liked ${what}`;
    case "COMMENTED":
      return `commented on ${what}`;
  }
}

/** Nobody's account is gone for good if they are only hidden: a missing actor is "Someone". */
export function actorName(n: Pick<NotificationItem, "actor">): string {
  return n.actor?.displayName ?? "Someone";
}
