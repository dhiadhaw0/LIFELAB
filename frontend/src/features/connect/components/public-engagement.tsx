"use client";

import { Skeleton } from "@/components/ui/skeleton";
import { useSession } from "@/features/auth/hooks";
import { useEngagement } from "../hooks";
import type { ContentType } from "../types";
import { CommentsSection } from "./comments-section";
import { EngagementBar } from "./engagement-bar";
import { ReportButton } from "./report-button";

/**
 * Everything social under a public article or experience: likes, saving, reporting and the comments.
 * The page itself is rendered on the server for anyone; this part knows who is looking.
 */
export function PublicEngagement({ type, id, authorId, subject }: { type: ContentType; id: string; authorId?: string; subject: string }) {
  const session = useSession();
  const engagement = useEngagement(type, id);
  const user = session.data;
  const next = type === "ARTICLE" ? `/p/${id}` : `/x/${id}`;

  return (
    <div className="mt-14 space-y-10 border-t border-border pt-8">
      <div className="flex flex-wrap items-center justify-between gap-3">
        {engagement.data ? (
          <EngagementBar type={type} id={id} engagement={engagement.data} signedIn={!!user} next={next} />
        ) : (
          <Skeleton className="h-8 w-48 rounded-lg" />
        )}
        {user && user.id !== authorId && <ReportButton targetType={type} targetId={id} subject={subject} />}
      </div>
      <CommentsSection type={type} id={id} signedIn={!!user} next={next} />
    </div>
  );
}
