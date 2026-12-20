"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";

const TABS = [
  { href: "/read", label: "Library", match: (p: string) => !p.startsWith("/read/lists") && !p.startsWith("/read/links") },
  { href: "/read/lists", label: "Reading lists", match: (p: string) => p.startsWith("/read/lists") },
  { href: "/read/links", label: "Saved links", match: (p: string) => p.startsWith("/read/links") },
];

/** Sub-navigation of the Read module. Route-based, so every view has its own address and back button. */
export function ReadNav() {
  const pathname = usePathname();
  return (
    <nav aria-label="Read sections" className="mb-8 flex gap-1 rounded-xl bg-sand/70 p-1 sm:w-fit">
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
