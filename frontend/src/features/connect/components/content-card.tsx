"use client";

import Link from "next/link";
import { UserAvatar } from "@/components/common/user-avatar";
import { timeAgo } from "../format";
import { CONTENT_LABEL, contentHref, profileHref, type ContentCard } from "../types";
import { EngagementBar } from "./engagement-bar";

/** A public article or experience in a feed, on a profile or among saved items. */
export function ContentCardView({ card }: { card: ContentCard }) {
  const href = contentHref(card.type, card.id);
  const author = card.author;
  return (
    <li className="flex gap-4 rounded-3xl bg-card p-4 shadow-soft ring-1 ring-border sm:p-5">
      {card.coverUrl && (
        // eslint-disable-next-line @next/next/no-img-element -- same-origin public file served by the API
        <img src={card.coverUrl} alt="" className="hidden size-28 shrink-0 rounded-2xl object-cover sm:block" />
      )}
      <div className="min-w-0 flex-1 space-y-2">
        <p className="flex flex-wrap items-center gap-x-2 text-xs text-muted-foreground">
          <span className="font-medium tracking-wide text-terracotta uppercase">{CONTENT_LABEL[card.type]}</span>
          <time dateTime={card.at}>{timeAgo(card.at)}</time>
        </p>
        <h3 dir="auto" className="font-heading text-xl leading-snug font-semibold">
          <Link href={href} className="hover:text-terracotta">
            {card.title}
          </Link>
        </h3>
        {card.summary && <p dir="auto" className="line-clamp-2 max-w-prose text-sm text-muted-foreground">{card.summary}</p>}
        {author && (
          <p className="flex items-center gap-2 text-sm">
            <UserAvatar name={author.displayName} src={author.avatarUrl} size="sm" />
            {author.profilePublic ? (
              <Link href={profileHref(author.id)} className="font-medium hover:text-terracotta">
                {author.displayName}
              </Link>
            ) : (
              <span className="font-medium">{author.displayName}</span>
            )}
          </p>
        )}
        <EngagementBar type={card.type} id={card.id} engagement={card.engagement} signedIn commentsHref={`${href}#comments`} />
      </div>
    </li>
  );
}

export function ContentList({ cards }: { cards: ContentCard[] }) {
  return <ul className="space-y-4">{cards.map((c) => <ContentCardView key={`${c.type}-${c.id}`} card={c} />)}</ul>;
}
