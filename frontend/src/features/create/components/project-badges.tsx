import { Badge } from "@/components/ui/badge";
import { DIFFICULTY_LABEL, STATUS_LABEL, type Difficulty, type ProjectStatus } from "../types";

const STYLE: Record<ProjectStatus, string> = {
  PLANNED: "bg-sand text-muted-foreground",
  IN_PROGRESS: "bg-terracotta/15 text-terracotta-ink",
  PAUSED: "bg-sand text-foreground/70",
  COMPLETED: "bg-secondary text-secondary-foreground",
};

export function ProjectStatusBadge({ status }: { status: ProjectStatus }) {
  return <Badge className={`${STYLE[status]} border-0`}>{STATUS_LABEL[status]}</Badge>;
}

export function DifficultyBadge({ difficulty }: { difficulty: Difficulty | undefined }) {
  if (!difficulty) return null;
  return (
    <Badge variant="outline" className="font-normal text-muted-foreground">
      {DIFFICULTY_LABEL[difficulty]}
    </Badge>
  );
}
