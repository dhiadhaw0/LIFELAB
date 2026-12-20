"use client";

import { ChevronLeft, ChevronRight, Plus, Target } from "lucide-react";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { useGoals } from "../hooks";
import { GOAL_STATUS_LABEL, type GoalStatus } from "../types";
import { GoalCard } from "./goal-card";
import { GoalForm } from "./goal-form";

const PAGE_SIZE = 12;
const TABS: { value: GoalStatus | ""; label: string }[] = [
  { value: "", label: "All" },
  { value: "ACTIVE", label: GOAL_STATUS_LABEL.ACTIVE },
  { value: "ACHIEVED", label: GOAL_STATUS_LABEL.ACHIEVED },
  { value: "PAUSED", label: GOAL_STATUS_LABEL.PAUSED },
  { value: "LET_GO", label: GOAL_STATUS_LABEL.LET_GO },
];

export function GoalsPage() {
  const router = useRouter();
  const [status, setStatus] = useState<GoalStatus | "">("");
  const [page, setPage] = useState(0);
  const [adding, setAdding] = useState(false);
  const goals = useGoals({ status: status || undefined, page, size: PAGE_SIZE });
  const data = goals.data;

  return (
    <>
      <PageHeader
        eyebrow="Grow"
        title="Goals"
        description="What you would like to move towards. Break a goal into small steps, pause it when life asks for it, and let it go when it no longer fits."
        action={
          !adding && (
            <Button type="button" onClick={() => setAdding(true)}>
              <Plus aria-hidden /> New goal
            </Button>
          )
        }
      />

      {adding && (
        <section aria-label="New goal" className="mb-8 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
          <h2 className="mb-4 font-heading text-xl font-semibold">New goal</h2>
          <GoalForm onSaved={(g) => router.push(`/grow/goals/${g.id}`)} onCancel={() => setAdding(false)} />
        </section>
      )}

      <div role="tablist" aria-label="Goal status" className="mb-6 flex gap-1 overflow-x-auto rounded-xl bg-sand/70 p-1 sm:w-fit">
        {TABS.map((t) => (
          <button
            key={t.label}
            role="tab"
            type="button"
            aria-selected={status === t.value}
            onClick={() => {
              setStatus(t.value);
              setPage(0);
            }}
            className={`flex-1 rounded-lg px-4 py-1.5 text-sm font-medium whitespace-nowrap transition sm:flex-none ${
              status === t.value ? "bg-card shadow-soft" : "text-muted-foreground hover:text-foreground"
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {goals.isPending && (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-busy="true" aria-label="Loading your goals">
          <Skeleton className="h-40 rounded-3xl" />
          <Skeleton className="h-40 rounded-3xl" />
          <Skeleton className="hidden h-40 rounded-3xl lg:block" />
        </div>
      )}
      {goals.isError && <FormAlert>Could not load your goals. Please try again.</FormAlert>}

      {data && data.items.length === 0 && (
        <EmptyState
          icon={<Target />}
          title={status ? "No goal here" : "No goals yet"}
          description={status ? "Goals with that status will appear here." : "Start with something small that matters to you. You can always change it later."}
        />
      )}

      {data && data.items.length > 0 && (
        <div className={goals.isPlaceholderData ? "opacity-60 transition-opacity" : "transition-opacity"}>
          <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-label="Goals">
            {data.items.map((g) => (
              <GoalCard key={g.id} goal={g} />
            ))}
          </ul>
          {data.totalPages > 1 && (
            <nav aria-label="Pages" className="mt-6 flex items-center justify-between text-sm">
              <Button variant="ghost" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                <ChevronLeft aria-hidden /> Previous
              </Button>
              <span className="text-muted-foreground">
                Page {data.page + 1} of {data.totalPages}
              </span>
              <Button variant="ghost" disabled={data.last} onClick={() => setPage((p) => p + 1)}>
                Next <ChevronRight aria-hidden />
              </Button>
            </nav>
          )}
        </div>
      )}
    </>
  );
}
