import { CalendarDays } from "lucide-react";
import Link from "next/link";
import { ProgressBar } from "@/components/common/progress-bar";
import { Badge } from "@/components/ui/badge";
import { formatDay } from "../format";
import { GOAL_STATUS_LABEL, type GoalStatus, type GoalSummary } from "../types";

const STYLE: Record<GoalStatus, string> = {
  ACTIVE: "bg-terracotta/15 text-terracotta-ink",
  ACHIEVED: "bg-secondary text-secondary-foreground",
  PAUSED: "bg-sand text-muted-foreground",
  LET_GO: "bg-sand text-muted-foreground",
};

export function GoalStatusBadge({ status }: { status: GoalStatus }) {
  return <Badge className={`${STYLE[status]} border-0`}>{GOAL_STATUS_LABEL[status]}</Badge>;
}

export function GoalCard({ goal }: { goal: GoalSummary }) {
  const when = goal.status === "ACHIEVED" && goal.achievedOn ? `Achieved ${formatDay(goal.achievedOn)}` : goal.targetDate ? `Aiming for ${formatDay(goal.targetDate)}` : undefined;
  return (
    <li className="flex flex-col gap-3 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border transition hover:ring-terracotta/40">
      <div className="min-w-0 space-y-1">
        <Link
          href={`/grow/goals/${goal.id}`}
          className="block truncate font-heading text-lg font-semibold hover:text-terracotta focus-visible:text-terracotta focus-visible:outline-none"
        >
          {goal.title}
        </Link>
        {goal.category && <p className="truncate text-sm text-muted-foreground">{goal.category}</p>}
      </div>
      <div className="flex flex-wrap items-center gap-2">
        <GoalStatusBadge status={goal.status} />
      </div>
      <div className="mt-auto space-y-1">
        <ProgressBar percent={goal.progressPercent} label={`Progress on ${goal.title}`} />
        <p className="text-xs text-muted-foreground">
          {goal.progressPercent}%
          {goal.milestoneCount > 0 && ` · ${goal.milestonesDone} of ${goal.milestoneCount} ${goal.milestoneCount === 1 ? "step" : "steps"}`}
        </p>
        {when && (
          <p className="flex items-center gap-1 text-xs text-muted-foreground">
            <CalendarDays className="size-3.5" aria-hidden /> {when}
          </p>
        )}
      </div>
    </li>
  );
}
