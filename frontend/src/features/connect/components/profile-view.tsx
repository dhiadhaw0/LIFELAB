"use client";

import { Newspaper } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { UserAvatar } from "@/components/common/user-avatar";
import { Skeleton } from "@/components/ui/skeleton";
import { useSession } from "@/features/auth/hooks";
import { memberSince, plural } from "../format";
import { usePeopleList, useProfile, useProfileContent } from "../hooks";
import { ContentCardView } from "./content-card";
import { FollowButton } from "./follow-button";
import { Pager } from "./pager";
import { PeopleList } from "./person-row";
import { ReportButton } from "./report-button";

type Tab = "shared" | "followers" | "following";

function SharedList({ id }: { id: string }) {
  const [page, setPage] = useState(0);
  const content = useProfileContent(id, page);
  const data = content.data;
  if (!data) return content.isError ? <FormAlert>Could not load what this person shared.</FormAlert> : <Skeleton className="h-32 rounded-3xl" />;
  if (data.items.length === 0) {
    return <EmptyState icon={<Newspaper />} title="Nothing shared yet" description="Published articles and public experiences will appear here." />;
  }
  return (
    <>
      <ul className="space-y-4">{data.items.map((c) => <ContentCardView key={`${c.type}-${c.id}`} card={c} />)}</ul>
      <Pager page={page} totalPages={data.totalPages} onPage={setPage} label="Shared pages" />
    </>
  );
}

function PeopleTab({ kind, id }: { kind: "followers" | "following"; id: string }) {
  const [page, setPage] = useState(0);
  const list = usePeopleList(kind, id, page, true);
  const data = list.data;
  if (!data) return list.isError ? <FormAlert>Could not load this list.</FormAlert> : <Skeleton className="h-24 rounded-3xl" />;
  if (data.items.length === 0) {
    return <p className="text-sm text-muted-foreground">Nobody to show here. People with a private profile are never listed.</p>;
  }
  return (
    <>
      <PeopleList people={data.items} />
      <Pager page={page} totalPages={data.totalPages} onPage={setPage} label={`${kind} pages`} />
    </>
  );
}

/** A public profile. Readable by anyone; following needs a session. */
export function ProfileView({ id }: { id: string }) {
  const profile = useProfile(id);
  const user = useSession().data;
  const [tab, setTab] = useState<Tab>("shared");
  const p = profile.data;

  if (profile.isPending) return <Skeleton className="h-48 rounded-3xl" />;
  if (profile.isError || !p) return <FormAlert>This profile is private or does not exist.</FormAlert>;

  const tabs: { id: Tab; label: string }[] = [
    { id: "shared", label: `Shared (${p.publicItems})` },
    ...(user ? ([{ id: "followers", label: `Followers (${p.followers})` }, { id: "following", label: `Following (${p.following})` }] as const) : []),
  ];

  return (
    <div className="space-y-8">
      <header className="flex flex-wrap items-start gap-5">
        <UserAvatar name={p.displayName} src={p.avatarUrl} size="lg" />
        <div className="min-w-0 flex-1 space-y-2">
          <h1 className="font-heading text-4xl leading-tight font-semibold">{p.displayName}</h1>
          {p.bio && <p dir="auto" className="max-w-prose whitespace-pre-line text-muted-foreground">{p.bio}</p>}
          <p className="text-sm text-muted-foreground">
            Member since {memberSince(p.memberSince)} · {plural(p.followers, "follower")} · {plural(p.following, "person", "people")} followed
          </p>
        </div>
        <div className="flex flex-col items-end gap-2">
          {user && !p.me && <FollowButton userId={p.id} name={p.displayName} following={p.followedByMe} />}
          {!user && (
            <Link href={`/login?next=${encodeURIComponent(`/u/${p.id}`)}`} className="text-sm text-terracotta underline-offset-4 hover:underline">
              Log in to follow
            </Link>
          )}
          {p.me && (
            <Link href="/settings" className="text-sm text-terracotta underline-offset-4 hover:underline">
              Edit your profile
            </Link>
          )}
          {user && !p.me && <ReportButton targetType="PROFILE" targetId={p.id} subject={`${p.displayName}'s profile`} />}
        </div>
      </header>

      <div role="tablist" aria-label="Profile sections" className="flex gap-1 overflow-x-auto rounded-xl bg-sand/70 p-1 sm:w-fit">
        {tabs.map((t) => (
          <button
            key={t.id}
            role="tab"
            type="button"
            aria-selected={tab === t.id}
            onClick={() => setTab(t.id)}
            className={`rounded-lg px-4 py-1.5 text-sm font-medium whitespace-nowrap transition ${tab === t.id ? "bg-card shadow-soft" : "text-muted-foreground hover:text-foreground"}`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {tab === "shared" && <SharedList id={p.id} />}
      {tab === "followers" && user && <PeopleTab kind="followers" id={p.id} />}
      {tab === "following" && user && <PeopleTab kind="following" id={p.id} />}
    </div>
  );
}
