"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useState } from "react";
import { Ellipsis } from "lucide-react";
import { Sheet, SheetContent, SheetHeader, SheetTitle } from "@/components/ui/sheet";
import { cn } from "@/lib/utils";
import { NAV_ITEMS, PRIMARY_MOBILE_HREFS, isActive } from "@/lib/navigation";
import { UserMenu } from "@/features/auth/components/user-menu";
import { NavLink } from "./nav-link";
import { Logo } from "./logo";

const tabBase =
  "flex flex-1 flex-col items-center gap-1 py-2 text-[11px] font-medium outline-none focus-visible:ring-3 focus-visible:ring-ring/50 rounded-lg";

export function MobileNav() {
  const pathname = usePathname();
  const [open, setOpen] = useState(false);
  const primary = NAV_ITEMS.filter((i) => PRIMARY_MOBILE_HREFS.includes(i.href));
  const moreActive = !primary.some((i) => isActive(pathname, i.href));

  return (
    <>
      <header className="sticky top-0 z-30 flex items-center justify-between border-b border-border bg-background/90 px-5 py-3 backdrop-blur lg:hidden">
        <Logo />
      </header>

      <nav
        aria-label="Primary"
        className="fixed inset-x-0 bottom-0 z-30 flex border-t border-border bg-background/95 px-2 pb-[env(safe-area-inset-bottom)] backdrop-blur lg:hidden"
      >
        {primary.map((item) => {
          const active = isActive(pathname, item.href);
          const Icon = item.icon;
          return (
            <Link
              key={item.href}
              href={item.href}
              aria-current={active ? "page" : undefined}
              className={cn(tabBase, active ? "text-terracotta" : "text-muted-foreground")}
            >
              <Icon className="size-5" aria-hidden />
              {item.label}
            </Link>
          );
        })}
        <button
          type="button"
          onClick={() => setOpen(true)}
          aria-haspopup="dialog"
          className={cn(tabBase, moreActive ? "text-terracotta" : "text-muted-foreground")}
        >
          <Ellipsis className="size-5" aria-hidden />
          More
        </button>
      </nav>

      <Sheet open={open} onOpenChange={setOpen}>
        <SheetContent side="bottom" className="rounded-t-3xl px-4 pb-8">
          <SheetHeader>
            <SheetTitle>Menu</SheetTitle>
          </SheetHeader>
          <nav aria-label="All sections" className="grid grid-cols-1 gap-1 px-2">
            {NAV_ITEMS.map((item) => (
              <NavLink key={item.href} item={item} onNavigate={() => setOpen(false)} />
            ))}
          </nav>
          <div className="mt-4 border-t border-border px-2 pt-4">
            <UserMenu />
          </div>
        </SheetContent>
      </Sheet>
    </>
  );
}
