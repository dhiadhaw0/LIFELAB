"use client";

import { ArrowLeft, Check, FileQuestion, PartyPopper, Undo2 } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { ConfirmButton } from "@/components/common/confirm-button";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { ProgressBar } from "@/components/common/progress-bar";
import { Badge } from "@/components/ui/badge";
import { Button, buttonVariants } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { Textarea } from "@/components/ui/textarea";
import { isApiError } from "@/lib/api/errors";
import { cn } from "@/lib/utils";
import { formatDay, standing } from "../format";
import { useChallenge, useChallengeMutations } from "../hooks";
import { AREA_LABEL, CHALLENGE_STATUS_LABEL, type Challenge, type ChallengeDay } from "../types";

function DayRow({ challenge, day }: { challenge: Challenge; day: ChallengeDay }) {
  const { markDay, unmarkDay } = useChallengeMutations();
  const [writing, setWriting] = useState(false);
  const [note, setNote] = useState(day.note ?? "");
  const letGo = challenge.status === "LET_GO";
  const isToday = day.number === challenge.todayNumber;
  const error = markDay.error ?? unmarkDay.error;
  const busy = markDay.isPending || unmarkDay.isPending;

  return (
    <li
      aria-label={`Day ${day.number}`}
      className={cn(
        "rounded-2xl p-4 ring-1 ring-border",
        day.done ? "bg-secondary/40" : day.unlocked ? "bg-card shadow-soft" : "bg-sand/40 text-muted-foreground",
        isToday && !day.done && "ring-terracotta/50",
      )}
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="min-w-0 space-y-0.5">
          <p className="text-sm font-semibold">
            Day {day.number}
            {isToday && <span className="ml-2 text-xs font-medium text-terracotta">Today</span>}
          </p>
          <p className="text-xs text-muted-foreground">{day.done && day.doneOn ? `Done ${formatDay(day.doneOn)}` : formatDay(day.date)}</p>
          {day.prompt && <p className="pt-1 text-sm">{day.prompt}</p>}
          {day.done && day.note && !writing && <p className="pt-1 text-sm whitespace-pre-line text-muted-foreground">{day.note}</p>}
        </div>
        <div className="flex flex-wrap items-center gap-2">
          {day.done ? (
            <>
              <span className="inline-flex items-center gap-1 text-sm font-medium text-terracotta">
                <Check className="size-4" aria-hidden /> Done
              </span>
              <Button type="button" variant="ghost" size="sm" disabled={busy} onClick={() => setWriting((w) => !w)}>
                {day.note ? "Edit note" : "Add a note"}
              </Button>
              <Button
                type="button"
                variant="ghost"
                size="sm"
                disabled={busy}
                aria-label={`Undo day ${day.number}`}
                onClick={() => unmarkDay.mutate({ id: challenge.id, day: day.number })}
              >
                <Undo2 aria-hidden /> Undo
              </Button>
            </>
          ) : day.unlocked && !letGo ? (
            <>
              <Button type="button" variant="ghost" size="sm" disabled={busy} onClick={() => setWriting((w) => !w)}>
                Add a note
              </Button>
              <Button
                type="button"
                size="sm"
                disabled={busy}
                aria-label={`Mark day ${day.number} done`}
                onClick={() => markDay.mutate({ id: challenge.id, day: day.number, note: note.trim() || undefined })}
              >
                <Check aria-hidden /> Done
              </Button>
            </>
          ) : (
            <span className="text-xs">{letGo ? "Let go" : "Not yet"}</span>
          )}
        </div>
      </div>
      {writing && (
        <div className="mt-3 space-y-2">
          <label htmlFor={`note-${day.number}`} className="sr-only">
            Note for day {day.number}
          </label>
          <Textarea id={`note-${day.number}`} rows={2} maxLength={500} value={note} onChange={(e) => setNote(e.target.value)} />
          {day.done && (
            <Button
              type="button"
              size="sm"
              disabled={busy}
              onClick={() => markDay.mutate({ id: challenge.id, day: day.number, note: note.trim() || undefined }, { onSuccess: () => setWriting(false) })}
            >
              Save note
            </Button>
          )}
        </div>
      )}
      {error && <FormAlert>{isApiError(error) ? error.message : "Something went wrong. Please try again."}</FormAlert>}
    </li>
  );
}

export function ChallengeDetail({ id }: { id: string }) {
  const router = useRouter();
  const q = useChallenge(id);
  const { setStatus, remove } = useChallengeMutations();
  const c = q.data;

  const back = (
    <Link href="/inspire/challenges" className={cn(buttonVariants({ variant: "ghost" }), "mb-4 -ml-3")}>
      <ArrowLeft aria-hidden /> All challenges
    </Link>
  );

  if (!c) {
    if (q.isError) {
      return (
        <>
          {back}
          <EmptyState icon={<FileQuestion />} title="Challenge not found" description="It may have been deleted." />
        </>
      );
    }
    return <Skeleton className="h-64 rounded-3xl" aria-busy="true" aria-label="Loading the challenge" />;
  }

  const percent = Math.round((c.doneDays / c.totalDays) * 100);
  const failed = setStatus.error ?? remove.error;

  return (
    <>
      {back}
      <header className="mb-8 space-y-3">
        <div className="flex flex-wrap items-center gap-2">
          <Badge className={`border-0 ${c.status === "ACTIVE" ? "bg-terracotta/15 text-terracotta-ink" : "bg-sand text-muted-foreground"}`}>
            {CHALLENGE_STATUS_LABEL[c.status]}
          </Badge>
          {c.area && <Badge className="border-0 bg-sand text-muted-foreground">{AREA_LABEL[c.area]}</Badge>}
        </div>
        <h1 className="font-heading text-3xl font-semibold">{c.title}</h1>
        {c.description && <p className="max-w-prose text-muted-foreground">{c.description}</p>}
        <div className="max-w-md space-y-1">
          <ProgressBar percent={percent} label={`Progress on ${c.title}`} />
          <p className="text-sm text-muted-foreground">
            {c.doneDays} of {c.totalDays} days · {standing(c)}
          </p>
        </div>
        {c.status === "COMPLETED" && (
          <p className="flex items-center gap-2 text-sm font-medium text-terracotta" role="status">
            <PartyPopper className="size-4" aria-hidden /> You did it{c.completedOn ? `, on ${formatDay(c.completedOn)}` : ""}.
          </p>
        )}
        {failed && <FormAlert>{isApiError(failed) ? failed.message : "Something went wrong. Please try again."}</FormAlert>}
        <div className="flex flex-wrap items-center gap-2">
          {c.status === "ACTIVE" && (
            <Button type="button" variant="secondary" disabled={setStatus.isPending} onClick={() => setStatus.mutate({ id: c.id, status: "LET_GO" })}>
              Let this go for now
            </Button>
          )}
          {c.status === "LET_GO" && (
            <Button type="button" variant="secondary" disabled={setStatus.isPending} onClick={() => setStatus.mutate({ id: c.id, status: "ACTIVE" })}>
              Pick it up again
            </Button>
          )}
          <ConfirmButton label="Delete" onConfirm={() => remove.mutate(c.id, { onSuccess: () => router.push("/inspire/challenges") })} disabled={remove.isPending} />
        </div>
      </header>

      <ol className="space-y-3" aria-label="Days">
        {c.days.map((d) => (
          <DayRow key={`${d.number}-${d.done}-${d.note ?? ""}`} challenge={c} day={d} />
        ))}
      </ol>
    </>
  );
}
