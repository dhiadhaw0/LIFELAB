import { Badge } from "@/components/ui/badge";
import { Card, CardContent } from "@/components/ui/card";
import { PageHeader } from "./page-header";
import { EmptyState } from "./empty-state";
import type { NavItem } from "@/lib/navigation";

/**
 * Honest placeholder for modules that are not built yet. It says so explicitly and lists what is
 * planned; it has no fake data and no controls that pretend to work.
 */
export function ModulePlaceholder({ item, phase, planned }: { item: NavItem; phase: string; planned: string[] }) {
  return (
    <>
      <PageHeader
        eyebrow={item.label}
        title={item.label}
        description={item.blurb}
        action={<Badge variant="secondary">Planned · {phase}</Badge>}
      />
      <Card className="rounded-3xl shadow-soft">
        <CardContent className="grid gap-8 p-6 sm:p-8 md:grid-cols-2">
          <EmptyState
            icon={<item.icon />}
            title="Not available yet"
            description={`${item.label} is on the roadmap for ${phase}. Nothing here is saved or simulated yet.`}
          />
          <div>
            <h2 className="font-heading text-xl font-semibold">What is coming</h2>
            <ul className="mt-4 space-y-2.5 text-sm text-muted-foreground">
              {planned.map((p) => (
                <li key={p} className="flex gap-3">
                  <span className="mt-2 size-1.5 shrink-0 rounded-full bg-terracotta" aria-hidden />
                  {p}
                </li>
              ))}
            </ul>
          </div>
        </CardContent>
      </Card>
    </>
  );
}
