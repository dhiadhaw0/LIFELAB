import { Compass, MapPin, Plane, Sparkles } from "lucide-react";
import type { ComponentType } from "react";
import { Badge } from "@/components/ui/badge";
import { KIND_LABEL, STATUS_LABEL, type ExperienceKind, type ExperienceStatus } from "../types";

const STYLE: Record<ExperienceStatus, string> = {
  WISHLIST: "bg-sand text-muted-foreground",
  PLANNED: "bg-terracotta/15 text-terracotta-ink",
  DONE: "bg-secondary text-secondary-foreground",
};

export const KIND_ICON: Record<ExperienceKind, ComponentType<{ className?: string; "aria-hidden"?: boolean }>> = {
  PLACE: MapPin,
  ACTIVITY: Sparkles,
  TRIP: Plane,
};

export function ExperienceStatusBadge({ status }: { status: ExperienceStatus }) {
  return <Badge className={`${STYLE[status]} border-0`}>{STATUS_LABEL[status]}</Badge>;
}

export function KindBadge({ kind }: { kind: ExperienceKind }) {
  const Icon = KIND_ICON[kind] ?? Compass;
  return (
    <Badge variant="outline" className="gap-1 font-normal text-muted-foreground">
      <Icon className="size-3" aria-hidden /> {KIND_LABEL[kind]}
    </Badge>
  );
}
