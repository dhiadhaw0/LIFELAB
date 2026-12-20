"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";

const TABS = [
  { href: "/grow", label: "Today", match: (p: string) => p === "/grow" },
  { href: "/grow/goals", label: "Goals", match: (p: string) => p.startsWith("/grow/goals") },
  { href: "/grow/habits", label: "Habits", match: (p: string) => p.startsWith("/grow/habits") },
  { href: "/grow/journal", label: "Journal", match: (p: string) => p.startsWith("/grow/journal") },
  { href: "/grow/mood", label: "Mood", match: (p: string) => p.startsWith("/grow/mood") },
];

/** Sub-navigation of the Grow module. Route-based, so every view has its own address and back button. */
export function GrowNav() {
  const pathname = usePathname();
  return (
    <nav aria-label="Grow sections" className="mb-8 flex gap-1 overflow-x-auto rounded-xl bg-sand/70 p-1 sm:w-fit">
      {TABS.map((t) => {
        const active = t.match(pathname);
        return (
          <Link
            key={t.href}
            href={t.href}
            aria-current={active ? "page" : undefined}
            className={`flex-1 rounded-lg px-4 py-1.5 text-center text-sm font-medium whitespace-nowrap transition sm:flex-none ${
              active ? "bg-card shadow-soft" : "text-muted-foreground hover:text-foreground"
            }`}
          >
            {t.label}
          </Link>
        );
      })}
    </nav>
  );
}
