import type { PostSummary } from "./types";

const month = new Intl.DateTimeFormat("en", { month: "long", year: "numeric" });

/** Groups posts under "December 2026"-style headings, keeping the incoming order (the writing history). */
export function groupByMonth(posts: PostSummary[], field: "updatedAt" | "createdAt"): { label: string; posts: PostSummary[] }[] {
  const groups: { label: string; posts: PostSummary[] }[] = [];
  for (const post of posts) {
    const label = month.format(new Date(post[field]));
    const last = groups[groups.length - 1];
    if (last && last.label === label) last.posts.push(post);
    else groups.push({ label, posts: [post] });
  }
  return groups;
}
