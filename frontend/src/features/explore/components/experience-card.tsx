import { CalendarDays, Globe, Heart, MapPin } from "lucide-react";
import Link from "next/link";
import { RatingDisplay } from "@/components/common/star-rating";
import { whenLabel } from "../format";
import type { ExperienceSummary } from "../types";
import { ExperienceCover } from "./experience-cover";
import { ExperienceStatusBadge, KindBadge } from "./experience-badges";

export function ExperienceCard({ experience: e }: { experience: ExperienceSummary }) {
  const when = whenLabel(e.status, e.startDate, e.endDate);
  return (
    <li className="flex flex-col gap-3 rounded-3xl bg-card p-3 shadow-soft ring-1 ring-border transition hover:ring-terracotta/40">
      <ExperienceCover url={e.coverUrl} title={e.title} />
      <div className="flex min-w-0 flex-1 flex-col gap-2 px-1.5 pb-1.5">
        <div className="min-w-0">
          <div className="flex items-center gap-2">
            <Link
              href={`/explore/${e.id}`}
              className="block min-w-0 flex-1 truncate font-heading text-lg font-semibold hover:text-terracotta focus-visible:text-terracotta focus-visible:outline-none"
            >
              {e.title}
            </Link>
            {e.favorite && <Heart className="size-4 shrink-0 fill-terracotta text-terracotta" role="img" aria-label="Favourite" />}
          </div>
          {e.location && (
            <p className="flex items-center gap-1 truncate text-sm text-muted-foreground">
              <MapPin className="size-3.5 shrink-0" aria-hidden /> <span className="truncate">{e.location}</span>
            </p>
          )}
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <ExperienceStatusBadge status={e.status} />
          <KindBadge kind={e.kind} />
          {e.visibility === "PUBLIC" && (
            <span className="inline-flex items-center gap-1 text-xs text-muted-foreground">
              <Globe className="size-3.5" aria-hidden /> Public
            </span>
          )}
        </div>
        <div className="mt-auto space-y-1 pt-1">
          <RatingDisplay value={e.rating} />
          {when && (
            <p className="flex items-center gap-1 text-xs text-muted-foreground">
              <CalendarDays className="size-3.5" aria-hidden /> {when}
            </p>
          )}
        </div>
      </div>
    </li>
  );
}
