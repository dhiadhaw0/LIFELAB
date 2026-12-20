"use client";

import { ChevronLeft, ChevronRight, Pencil, Plus, Route } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { ConfirmButton } from "@/components/common/confirm-button";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { currentYear, formatDay, groupByMonth, monthTitle, yearRange } from "../format";
import { useMomentMutations, useTimeline } from "../hooks";
import { MODULE_LABEL, MOMENT_KIND_LABEL, momentHref, type Moment, type MomentModule } from "../types";
import { MomentForm } from "./moment-form";
import { MomentIcon } from "./moment-icon";

const PAGE_SIZE = 20;
const MODULES: { value: MomentModule | ""; label: string }[] = [
  { value: "", label: "Everything" },
  ...(["WRITE", "READ", "CREATE", "EXPLORE", "GROW", "JOURNEY"] as const).map((m) => ({ value: m, label: MODULE_LABEL[m] })),
];

function MomentItem({ moment }: { moment: Moment }) {
  const { remove } = useMomentMutations();
  const [editing, setEditing] = useState(false);
  const href = momentHref(moment);
  const own = moment.kind === "LIFE_MOMENT";

  if (editing) {
    return (
      <li className="rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
        <MomentForm moment={moment} onDone={() => setEditing(false)} />
      </li>
    );
  }

  return (
    <li className="flex gap-4 rounded-3xl bg-card p-4 shadow-soft ring-1 ring-border">
      <MomentIcon kind={moment.kind} />
      <div className="min-w-0 flex-1 space-y-1">
        <p className="flex flex-wrap items-center gap-x-2 text-xs text-muted-foreground">
          <span className="font-medium text-terracotta">{MOMENT_KIND_LABEL[moment.kind]}</span>
          <time dateTime={moment.date}>{formatDay(moment.date)}</time>
        </p>
        <h3 className="font-heading text-lg leading-snug font-semibold">
          {href ? (
            <Link href={href} className="hover:text-terracotta">
              {moment.title}
            </Link>
          ) : (
            moment.title
          )}
        </h3>
        {moment.detail && <p className="max-w-prose text-sm whitespace-pre-line text-muted-foreground">{moment.detail}</p>}
        {remove.isError && <FormAlert>Could not remove this moment. Please try again.</FormAlert>}
        {own && (
          <div className="flex flex-wrap gap-1 pt-1">
            <Button type="button" size="sm" variant="ghost" onClick={() => setEditing(true)}>
              <Pencil aria-hidden /> Edit<span className="sr-only"> {moment.title}</span>
            </Button>
            <ConfirmButton size="sm" label="Delete" confirmLabel="Yes, delete this moment" disabled={remove.isPending} onConfirm={() => remove.mutate(moment.id)} />
          </div>
        )}
      </div>
    </li>
  );
}

export function TimelinePage() {
  const [module, setModule] = useState<MomentModule | "">("");
  const [year, setYear] = useState<number | "">("");
  const [page, setPage] = useState(0);
  const [adding, setAdding] = useState(false);

  const thisYear = currentYear();
  const years = Array.from({ length: 12 }, (_, i) => thisYear - i);
  const range = year === "" ? {} : yearRange(year);
  const timeline = useTimeline({ module: module || undefined, ...range, page, size: PAGE_SIZE });
  const data = timeline.data;
  const filtering = module !== "" || year !== "";

  return (
    <>
      <PageHeader
        eyebrow="My Life Journey"
        title="Timeline"
        description="The moments that mark your life: what you published, finished, completed, lived and achieved, plus the ones you add yourself. It is made from your own activity and only you can see it."
        action={
          !adding && (
            <Button type="button" onClick={() => setAdding(true)}>
              <Plus aria-hidden /> Add a moment
            </Button>
          )
        }
      />

      {adding && (
        <section aria-label="New moment" className="mb-8 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
          <h2 className="mb-4 font-heading text-xl font-semibold">A moment of your own</h2>
          <MomentForm onDone={() => setAdding(false)} />
        </section>
      )}

      <div className="mb-8 flex flex-wrap items-end gap-4">
        <div role="tablist" aria-label="Part of LIFELAB" className="flex gap-1 overflow-x-auto rounded-xl bg-sand/70 p-1">
          {MODULES.map((m) => (
            <button
              key={m.label}
              role="tab"
              type="button"
              aria-selected={module === m.value}
              onClick={() => {
                setModule(m.value);
                setPage(0);
              }}
              className={`rounded-lg px-3.5 py-1.5 text-sm font-medium whitespace-nowrap transition ${
                module === m.value ? "bg-card shadow-soft" : "text-muted-foreground hover:text-foreground"
              }`}
            >
              {m.label}
            </button>
          ))}
        </div>
        <div className="space-y-1.5">
          <Label htmlFor="timeline-year">Year</Label>
          <select
            id="timeline-year"
            value={year}
            onChange={(e) => {
              setYear(e.target.value === "" ? "" : Number(e.target.value));
              setPage(0);
            }}
            className="h-10 rounded-lg border border-input bg-transparent px-2.5 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
          >
            <option value="">All years</option>
            {years.map((y) => (
              <option key={y} value={y}>
                {y}
              </option>
            ))}
          </select>
        </div>
      </div>

      {timeline.isPending && <Skeleton className="h-48 rounded-3xl" aria-busy="true" aria-label="Loading your timeline" />}
      {timeline.isError && <FormAlert>Could not load your timeline. Please try again.</FormAlert>}

      {data && data.items.length === 0 && (
        <EmptyState
          icon={<Route />}
          title={filtering ? "Nothing here" : "Your timeline starts here"}
          description={
            filtering
              ? "No moment matches these filters."
              : "Publish an article, finish a book, complete a project, live an experience or reach a goal and it will appear on its own. Or add a moment yourself."
          }
        />
      )}

      {data && data.items.length > 0 && (
        <div className={timeline.isPlaceholderData ? "opacity-60 transition-opacity" : "transition-opacity"}>
          <div className="space-y-8">
            {groupByMonth(data.items).map((g) => (
              <section key={g.month} aria-label={monthTitle(g.month)}>
                <h2 className="mb-3 font-heading text-2xl font-semibold">{monthTitle(g.month)}</h2>
                <ul className="space-y-3" aria-label={`Moments of ${monthTitle(g.month)}`}>
                  {g.items.map((m) => (
                    <MomentItem key={`${m.kind}-${m.id}`} moment={m} />
                  ))}
                </ul>
              </section>
            ))}
          </div>
          {data.totalPages > 1 && (
            <nav aria-label="Pages" className="mt-8 flex items-center justify-between text-sm">
              <Button variant="ghost" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                <ChevronLeft aria-hidden /> Newer
              </Button>
              <span className="text-muted-foreground">
                Page {data.page + 1} of {data.totalPages}
              </span>
              <Button variant="ghost" disabled={data.last} onClick={() => setPage((p) => p + 1)}>
                Older <ChevronRight aria-hidden />
              </Button>
            </nav>
          )}
        </div>
      )}
    </>
  );
}
