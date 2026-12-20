import type { ReactNode } from "react";
import { MobileNav } from "./mobile-nav";
import { Sidebar } from "./sidebar";

export function AppShell({ children }: { children: ReactNode }) {
  return (
    <div className="flex min-h-dvh">
      <Sidebar />
      <div className="flex min-w-0 flex-1 flex-col">
        <MobileNav />
        <main id="main" className="mx-auto w-full max-w-5xl flex-1 px-5 pt-8 pb-28 sm:px-8 lg:px-12 lg:pt-12 lg:pb-16">
          {children}
        </main>
      </div>
    </div>
  );
}
