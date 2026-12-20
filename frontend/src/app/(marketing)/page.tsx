import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { buttonVariants } from "@/components/ui/button";
import { Logo } from "@/components/layout/logo";
import { NAV_ITEMS } from "@/lib/navigation";
import { cn } from "@/lib/utils";

const UNIVERSES = NAV_ITEMS.filter((i) => !["/dashboard", "/settings", "/journey"].includes(i.href));

export default function LandingPage() {
  return (
    <div className="mx-auto flex min-h-dvh max-w-6xl flex-col px-6 sm:px-10">
      <header className="flex items-center justify-between py-6">
        <Logo href="/" />
        <nav aria-label="Account" className="flex items-center gap-2">
          <Link href="/login" className={cn(buttonVariants({ variant: "ghost" }), "h-9 px-4")}>
            Log in
          </Link>
          <Link href="/register" className={cn(buttonVariants({ variant: "outline" }), "h-9 px-4")}>
            Sign up
          </Link>
        </nav>
      </header>

      <main id="main" className="flex-1">
        <section className="py-16 sm:py-24">
          <p className="mb-5 text-xs font-medium tracking-[0.2em] text-terracotta uppercase">
            Explore. Learn. Create. Share.
          </p>
          <h1 className="max-w-3xl font-heading text-5xl leading-[1.05] font-semibold sm:text-7xl">
            Spend less time scrolling. More time <em className="text-terracotta not-italic">living</em>.
          </h1>
          <p className="mt-6 max-w-xl text-lg text-muted-foreground">
            LIFELAB is your personal workspace for writing, reading, making, travelling and growing, with a
            community to share it with when you choose to.
          </p>
          <div className="mt-9">
            <Link href="/register" className={cn(buttonVariants(), "h-11 gap-2 px-6 text-base")}>
              Start your journey <ArrowRight aria-hidden />
            </Link>
          </div>
        </section>

        <section aria-labelledby="universes" className="pb-24">
          <h2 id="universes" className="mb-8 font-heading text-2xl font-semibold">
            Six universes, one life
          </h2>
          <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {UNIVERSES.map(({ href, label, icon: Icon, blurb }) => (
              <li key={href} className="rounded-3xl bg-card p-6 shadow-soft ring-1 ring-border">
                <span className="grid size-10 place-items-center rounded-full bg-sand text-terracotta">
                  <Icon className="size-5" aria-hidden />
                </span>
                <h3 className="mt-5 font-heading text-xl font-semibold">{label}</h3>
                <p className="mt-1.5 text-sm text-muted-foreground">{blurb}</p>
              </li>
            ))}
          </ul>
        </section>
      </main>

      <footer className="border-t border-border py-6 text-sm text-muted-foreground">LIFELAB</footer>
    </div>
  );
}
