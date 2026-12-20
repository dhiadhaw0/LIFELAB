import { BookOpen, Compass, Flag, Hammer, PenLine, Sparkles, Sprout, type LucideIcon } from "lucide-react";
import type { MomentKind } from "../types";

const ICONS: Record<MomentKind, LucideIcon> = {
  ARTICLE_PUBLISHED: PenLine,
  BOOK_FINISHED: BookOpen,
  PROJECT_COMPLETED: Hammer,
  EXPERIENCE_VISITED: Compass,
  GOAL_ACHIEVED: Sprout,
  WIN_NOTED: Sparkles,
  LIFE_MOMENT: Flag,
};

/** The small round icon that tells at a glance which part of LIFELAB a moment comes from. */
export function MomentIcon({ kind, className = "" }: { kind: MomentKind; className?: string }) {
  const Icon = ICONS[kind];
  return (
    <span className={`flex size-9 shrink-0 items-center justify-center rounded-full bg-sand text-terracotta ${className}`}>
      <Icon className="size-4" aria-hidden />
    </span>
  );
}
