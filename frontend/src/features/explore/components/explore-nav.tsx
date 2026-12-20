"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";

const TABS = [
  { href: "/explore", label: "Journal", match: (p: string) => !p.startsWith("/explore/gallery") },
  { href: "/explore/gallery", label: "Gallery", match: (p: string) => p.startsWith("/explore/gallery") },
];

/** Sub-navigation of the Explore module. Route-based, so every view has its own address and back button. */
export function ExploreNav() {
  const pathname = usePathname();
  return (
    <nav aria-label="Explore sections" className="mb-8 flex gap-1 rounded-xl bg-sand/70 p-1 sm:w-fit">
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
