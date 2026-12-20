import type { Metadata } from "next";
import Link from "next/link";
import { BookOpen, Compass, Hammer, Lightbulb, ListChecks, PenLine, Route, Sprout } from "lucide-react";
import { EmptyState } from "@/components/common/empty-state";
import { PageHeader } from "@/components/common/page-header";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

export const metadata: Metadata = { title: "Dashboard" };

const SHORTCUTS = [
  { href: "/write", label: "Write", hint: "Capture a thought", icon: PenLine },
  { href: "/read", label: "Read", hint: "Open your library", icon: BookOpen },
  { href: "/create", label: "Create", hint: "Start a project", icon: Hammer },
  { href: "/explore", label: "Explore", hint: "Plan or remember a trip", icon: Compass },
  { href: "/grow", label: "Reflect", hint: "Check in with yourself", icon: Sprout },
];

// Editorial prompts, not data: kept static until personalised suggestions exist.
const SUGGESTIONS = [
  "Write three sentences about something that made you smile this week.",
  "Pick one book you have been meaning to start and read ten pages.",
  "Sketch or photograph one object on your desk.",
];

const SECTIONS = [
  { title: "Current projects", icon: Hammer, empty: "Start a creative project and it will live here.", href: "/create" },
  { title: "Currently reading", icon: BookOpen, empty: "Add a book to follow your reading progress.", href: "/read" },
  { title: "Recent articles", icon: PenLine, empty: "Your latest writing will appear here.", href: "/write" },
  { title: "Personal goals", icon: ListChecks, empty: "Set a goal at your own pace.", href: "/grow" },
  { title: "Recent experiences", icon: Compass, empty: "Document a place or experience.", href: "/explore" },
  { title: "Activity timeline", icon: Route, empty: "Meaningful moments will gather on your journey.", href: "/journey" },
];

export default function DashboardPage() {
  return (
    <>
      <PageHeader
        eyebrow="Welcome back"
        title="What would you like to do today?"
        description="Pick up where you left off, or start something new."
      />

      <section aria-label="Quick actions" className="mb-14 grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-5">
        {SHORTCUTS.map(({ href, label, hint, icon: Icon }) => (
          <Link
            key={href}
            href={href}
            className="group rounded-2xl bg-card p-4 shadow-soft ring-1 ring-border transition hover:-translate-y-0.5 hover:ring-terracotta/40 focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none"
          >
            <Icon className="size-5 text-terracotta" aria-hidden />
            <p className="mt-3 font-heading text-lg font-semibold">{label}</p>
            <p className="text-xs text-muted-foreground">{hint}</p>
          </Link>
        ))}
      </section>

      <div className="grid gap-5 md:grid-cols-2">
        {SECTIONS.map(({ title, icon: Icon, empty, href }) => (
          <Card key={title} className="rounded-3xl shadow-soft">
            <CardHeader>
              <CardTitle className="font-heading text-xl">{title}</CardTitle>
            </CardHeader>
            <CardContent>
              <EmptyState
                icon={<Icon />}
                title="Nothing here yet"
                description={empty}
                action={
                  <Link href={href} className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
                    Open
                  </Link>
                }
              />
            </CardContent>
          </Card>
        ))}

        <Card className="rounded-3xl shadow-soft md:col-span-2">
          <CardHeader>
            <CardTitle className="flex items-center gap-2 font-heading text-xl">
              <Lightbulb className="size-5 text-terracotta" aria-hidden /> Suggested for today
            </CardTitle>
          </CardHeader>
          <CardContent>
            <ul className="space-y-3 text-sm text-muted-foreground">
              {SUGGESTIONS.map((s) => (
                <li key={s} className="flex gap-3">
                  <span className="mt-2 size-1.5 shrink-0 rounded-full bg-terracotta" aria-hidden />
                  {s}
                </li>
              ))}
            </ul>
          </CardContent>
        </Card>
      </div>
    </>
  );
}
