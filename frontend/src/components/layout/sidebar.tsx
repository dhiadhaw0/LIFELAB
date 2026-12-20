"use client";

import { NAV_ITEMS } from "@/lib/navigation";
import { UserMenu } from "@/features/auth/components/user-menu";
import { Logo } from "./logo";
import { NavLink } from "./nav-link";

export function Sidebar() {
  const main = NAV_ITEMS.filter((i) => i.href !== "/settings");
  const settings = NAV_ITEMS.find((i) => i.href === "/settings")!;
  return (
    <aside className="sticky top-0 hidden h-dvh w-64 shrink-0 flex-col border-r border-sidebar-border bg-sidebar px-4 py-6 lg:flex">
      <div className="px-3 pb-8">
        <Logo />
        <p className="mt-1 text-xs text-muted-foreground">Explore. Learn. Create. Share.</p>
      </div>
      <nav aria-label="Main" className="flex flex-1 flex-col gap-1">
        {main.map((item) => (
          <NavLink key={item.href} item={item} />
        ))}
      </nav>
      <nav aria-label="Account" className="space-y-3 border-t border-sidebar-border pt-3">
        <NavLink item={settings} />
        <UserMenu />
      </nav>
    </aside>
  );
}
