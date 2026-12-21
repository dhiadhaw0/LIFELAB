import type { ReactNode } from "react";
import { Logo } from "@/components/layout/logo";

export default function AuthLayout({ children }: { children: ReactNode }) {
  return (
    <div className="flex min-h-dvh flex-col items-center px-5 py-10 sm:justify-center">
      <header className="mb-8 text-center">
        <Logo href="/" />
        <p className="mt-1 text-xs text-muted-foreground">Explore. Learn. Create. Share.</p>
      </header>
      <main id="main" className="w-full max-w-md">
        {children}
      </main>
    </div>
  );
}
