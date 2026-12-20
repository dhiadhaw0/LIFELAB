import { CalendarDays, ExternalLink, Lightbulb, MapPin } from "lucide-react";
import type { ReactNode } from "react";
import { RatingDisplay } from "@/components/common/star-rating";
import { formatCoordinates, mapUrl, whenLabel } from "../format";
import type { Experience } from "../types";
import { ExperienceStatusBadge, KindBadge } from "./experience-badges";

/**
 * The read-only description of an experience: shared by the owner's page and the public page, so what a reader sees
 * is exactly what the owner sees (minus the controls).
 */
export function ExperienceFacts({ experience: e, actions }: { experience: Experience; actions?: ReactNode }) {
  const when = whenLabel(e.status, e.startDate, e.endDate);
  const map = mapUrl(e);
  return (
    <div className="min-w-0 space-y-3">
      <h1 className="font-heading text-4xl leading-tight font-semibold">{e.title}</h1>
      <div className="flex flex-wrap items-center gap-2 text-sm text-muted-foreground">
        <ExperienceStatusBadge status={e.status} />
        <KindBadge kind={e.kind} />
        {e.category && <span>{e.category}</span>}
        <RatingDisplay value={e.rating} />
      </div>
      <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 text-sm">
        {e.location && (
          <>
            <dt className="flex items-center gap-1 text-muted-foreground">
              <MapPin className="size-3.5" aria-hidden /> Where
            </dt>
            <dd>{e.location}</dd>
          </>
        )}
        {when && (
          <>
            <dt className="flex items-center gap-1 text-muted-foreground">
              <CalendarDays className="size-3.5" aria-hidden /> When
            </dt>
            <dd>{when}</dd>
          </>
        )}
        {e.latitude !== undefined && e.longitude !== undefined && (
          <>
            <dt className="text-muted-foreground">Coordinates</dt>
            <dd>{formatCoordinates(e.latitude, e.longitude)}</dd>
          </>
        )}
      </dl>
      {map && (
        <a
          href={map}
          target="_blank"
          rel="noreferrer noopener"
          className="inline-flex items-center gap-1 text-sm font-medium text-terracotta underline-offset-4 hover:underline"
        >
          View on OpenStreetMap <ExternalLink className="size-3.5" aria-hidden />
          <span className="sr-only"> (opens in a new tab)</span>
        </a>
      )}
      {e.description && <p className="max-w-prose whitespace-pre-line">{e.description}</p>}
      {e.tips && (
        <aside aria-label="Tips" className="max-w-prose rounded-2xl bg-sand/60 p-4 text-sm">
          <p className="mb-1 flex items-center gap-1.5 font-medium">
            <Lightbulb className="size-4 text-terracotta" aria-hidden /> Tips
          </p>
          <p className="whitespace-pre-line">{e.tips}</p>
        </aside>
      )}
      {actions}
    </div>
  );
}
