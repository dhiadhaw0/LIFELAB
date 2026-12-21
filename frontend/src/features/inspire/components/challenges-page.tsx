"use client";

import { Flag, Plus } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { ProgressBar } from "@/components/common/progress-bar";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { isApiError } from "@/lib/api/errors";
import { Pager } from "@/features/connect/components/pager";
import { dayNumber, formatDay, plural, standing } from "../format";
import { useCatalog, useChallengeMutations, useChallenges } from "../hooks";
import { AREA_LABEL, CHALLENGE_STATUS_LABEL, type CatalogEntry, type ChallengeStatus, type ChallengeSummary } from "../types";
import { CustomChallengeForm } from "./custom-challenge-form";

const PAGE_SIZE = 12;
const TABS: { value: ChallengeStatus | ""; label: string }[] = [
  { value: "", label: "All" },
  { value: "ACTIVE", label: CHALLENGE_STATUS_LABEL.ACTIVE },
  { value: "COMPLETED", label: CHALLENGE_STATUS_LABEL.COMPLETED },
  { value: "LET_GO", label: CHALLENGE_STATUS_LABEL.LET_GO },
];

function ChallengeCard({ c }: { c: ChallengeSummary }) {
  const percent = Math.round((c.doneDays / c.totalDays) * 100);
  const todayNumber = dayNumber(c.startDate);
  return (
    <li className="flex flex-col gap-3 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border transition hover:ring-terracotta/40">
      <div className="min-w-0 space-y-1">
        <Link
          href={`/inspire/challenges/${c.id}`}
          className="block truncate font-heading text-lg font-semibold hover:text-terracotta focus-visible:text-terracotta focus-visible:outline-none"
        >
          {c.title}
        </Link>
        <div className="flex flex-wrap items-center gap-2">
          <Badge className={`border-0 ${c.status === "ACTIVE" ? "bg-terracotta/15 text-terracotta-ink" : "bg-sand text-muted-foreground"}`}>
            {CHALLENGE_STATUS_LABEL[c.status]}
          </Badge>
          {c.area && <Badge className="border-0 bg-sand text-muted-foreground">{AREA_LABEL[c.area]}</Badge>}
        </div>
      </div>
      <div className="mt-auto space-y-1">
        <ProgressBar percent={percent} label={`Progress on ${c.title}`} />
        <p className="text-xs text-muted-foreground">
          {c.doneDays} of {plural(c.totalDays, "day")} · {standing({ ...c, todayNumber })}
          {c.completedOn && ` · ${formatDay(c.completedOn)}`}
        </p>
      </div>
    </li>
  );
}

function CatalogCard({ entry, onStart, busy }: { entry: CatalogEntry; onStart: () => void; busy: boolean }) {
  return (
    <li className="flex flex-col gap-2 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
      <h3 className="font-heading text-lg font-semibold">{entry.title}</h3>
      <p className="text-sm text-muted-foreground">{entry.description}</p>
      <p className="text-xs text-muted-foreground">
        {AREA_LABEL[entry.area]} · {plural(entry.totalDays, "day")}
      </p>
      <Button type="button" variant="secondary" className="mt-auto self-start" disabled={busy} onClick={onStart} aria-label={`Start ${entry.title}`}>
        Start
      </Button>
    </li>
  );
}

export function ChallengesPage() {
  const router = useRouter();
  const [status, setStatus] = useState<ChallengeStatus | "">("");
  const [page, setPage] = useState(0);
  const [custom, setCustom] = useState(false);
  const list = useChallenges({ status: status || undefined, page, size: PAGE_SIZE });
  const catalog = useCatalog();
  const { start } = useChallengeMutations();
  const data = list.data;

  return (
    <>
      <PageHeader
        eyebrow="Inspire"
        title="Challenges"
        description="A few days of doing one small thing. Miss a day and nothing is lost: you can always catch up, or let a challenge go and come back to it."
        action={
          !custom && (
            <Button type="button" onClick={() => setCustom(true)}>
              <Plus aria-hidden /> Your own challenge
            </Button>
          )
        }
      />

      {start.isError && <FormAlert>{isApiError(start.error) ? start.error.message : "Could not start the challenge. Please try again."}</FormAlert>}

      {custom && (
        <section aria-label="New challenge" className="mb-8 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
          <h2 className="mb-4 font-heading text-xl font-semibold">Your own challenge</h2>
          <CustomChallengeForm onStarted={(c) => router.push(`/inspire/challenges/${c.id}`)} onCancel={() => setCustom(false)} />
        </section>
      )}

      <div role="tablist" aria-label="Challenge status" className="mb-6 flex gap-1 overflow-x-auto rounded-xl bg-sand/70 p-1 sm:w-fit">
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

      {!data ? (
        list.isError ? (
          <FormAlert>Could not load your challenges. Please try again.</FormAlert>
        ) : (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-busy="true" aria-label="Loading your challenges">
            <Skeleton className="h-36 rounded-3xl" />
            <Skeleton className="h-36 rounded-3xl" />
            <Skeleton className="hidden h-36 rounded-3xl lg:block" />
          </div>
        )
      ) : data.items.length === 0 ? (
        <EmptyState
          icon={<Flag />}
          title={status ? "No challenge here" : "No challenge yet"}
          description={status ? "Challenges with that status will appear here." : "Pick one below to begin, or make up your own."}
        />
      ) : (
        <div className={list.isPlaceholderData ? "opacity-60 transition-opacity" : "transition-opacity"}>
          <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-label="Challenges">
            {data.items.map((c) => (
              <ChallengeCard key={c.id} c={c} />
            ))}
          </ul>
          <Pager page={page} totalPages={data.totalPages} onPage={setPage} label="Challenge pages" />
        </div>
      )}

      <section aria-labelledby="catalog-heading" className="mt-12">
        <h2 id="catalog-heading" className="mb-4 font-heading text-2xl font-semibold">
          Ready to start
        </h2>
        {catalog.data ? (
          <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-label="Ready-made challenges">
            {catalog.data.map((e) => (
              <CatalogCard
                key={e.key}
                entry={e}
                busy={start.isPending}
                onStart={() => start.mutate({ catalogKey: e.key }, { onSuccess: (c) => router.push(`/inspire/challenges/${c.id}`) })}
              />
            ))}
          </ul>
        ) : catalog.isError ? (
          <FormAlert>Could not load the ready-made challenges.</FormAlert>
        ) : (
          <Skeleton className="h-36 rounded-3xl" />
        )}
      </section>
    </>
  );
}
