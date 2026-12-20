"use client";

import { SmilePlus } from "lucide-react";
import { useState } from "react";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { addDays, formatDay, localToday, relativeDay } from "../format";
import { useMood } from "../hooks";
import { ENERGY_LABEL, MOOD_LABEL, type MoodEntry } from "../types";
import { MoodCheckIn } from "./mood-check-in";
import { WellbeingNote } from "./wellbeing-note";

const DAYS = 30;

/** The last 30 days as bars. A day without a check-in is simply a short, quiet bar: it is not a gap to fill. */
function MoodChart({ entries, today }: { entries: MoodEntry[]; today: string }) {
  const byDay = new Map(entries.map((e) => [e.date, e]));
  const days = Array.from({ length: DAYS }, (_, i) => addDays(today, i - (DAYS - 1)));
  const average = entries.length ? entries.reduce((n, e) => n + e.mood, 0) / entries.length : undefined;

  return (
    <figure aria-label="Mood over the last 30 days">
      <div className="flex h-28 items-end gap-1" aria-hidden>
        {days.map((d) => {
          const e = byDay.get(d);
          return (
            <div key={d} className="flex h-full flex-1 flex-col justify-end" title={e ? `${formatDay(d)}: ${MOOD_LABEL[e.mood]}` : `${formatDay(d)}: no check-in`}>
              <div className={`w-full rounded-t-md ${e ? "bg-terracotta" : "bg-sand"}`} style={{ height: e ? `${e.mood * 20}%` : "4px" }} />
            </div>
          );
        })}
      </div>
      <figcaption className="mt-3 text-sm text-muted-foreground">
        {entries.length === 0
          ? "No check-ins in the last 30 days."
          : `${entries.length} ${entries.length === 1 ? "check-in" : "check-ins"} in the last 30 days, ${MOOD_LABEL[Math.round(average!)].toLowerCase()} on average (${average!.toFixed(1)} out of 5).`}
      </figcaption>
      <ul className="sr-only" aria-label="Check-ins by day">
        {entries.map((e) => (
          <li key={e.date}>
            {formatDay(e.date)}: {MOOD_LABEL[e.mood]}
          </li>
        ))}
      </ul>
    </figure>
  );
}

export function MoodPage() {
  const today = localToday();
  const [date, setDate] = useState(today);
  const mood = useMood(DAYS);
  const entries = mood.data ?? [];
  const existing = entries.find((e) => e.date === date);
  const history = [...entries].reverse();

  return (
    <>
      <PageHeader
        eyebrow="Grow"
        title="Mood"
        description="A quick check-in on how the day feels, if you want one. There are no right answers, and nothing is ever made of it but a picture for you."
      />

      <div className="grid gap-5 lg:grid-cols-2">
        <section aria-label="Check-in" className="space-y-4 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
          <h2 className="font-heading text-xl font-semibold">Check-in</h2>
          <div className="flex flex-wrap items-end gap-2">
            <div className="space-y-1.5">
              <Label htmlFor="mood-day">Day</Label>
              <input
                id="mood-day"
                type="date"
                value={date}
                min={addDays(today, -(DAYS - 1))}
                max={today}
                onChange={(e) => e.target.value && setDate(e.target.value)}
                className="h-10 rounded-lg border border-input bg-transparent px-2.5 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
              />
            </div>
            {date !== today && (
              <Button type="button" variant="ghost" onClick={() => setDate(today)}>
                Back to today
              </Button>
            )}
          </div>
          {mood.isPending ? (
            <Skeleton className="h-48 rounded-2xl" />
          ) : (
            // Keyed by day: choosing another day starts from that day's own check-in.
            <MoodCheckIn key={`${date}:${existing ? "saved" : "new"}`} date={date} existing={existing} />
          )}
        </section>

        <section aria-label="The last 30 days" className="space-y-4 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
          <h2 className="font-heading text-xl font-semibold">The last 30 days</h2>
          {mood.isError && <FormAlert>Could not load your check-ins. Please try again.</FormAlert>}
          {mood.data && <MoodChart entries={entries} today={today} />}
        </section>
      </div>

      <section aria-label="Check-in history" className="mt-8 space-y-4">
        <h2 className="font-heading text-2xl font-semibold">History</h2>
        {mood.data && history.length === 0 && (
          <EmptyState icon={<SmilePlus />} title="No check-ins yet" description="Your check-ins will gather here, newest first." />
        )}
        {history.length > 0 && (
          <ul className="space-y-3" aria-label="Check-ins">
            {history.map((e) => (
              <li key={e.date} className="flex flex-wrap items-start justify-between gap-3 rounded-2xl bg-card px-4 py-3 shadow-soft ring-1 ring-border">
                <div className="min-w-0 space-y-0.5">
                  <p className="text-sm font-medium">
                    {relativeDay(e.date, today)} · {MOOD_LABEL[e.mood]}
                    {e.energy !== undefined && <span className="font-normal text-muted-foreground"> · energy {ENERGY_LABEL[e.energy].toLowerCase()}</span>}
                  </p>
                  {e.note && <p className="max-w-prose text-sm whitespace-pre-line text-muted-foreground">{e.note}</p>}
                </div>
                <Button type="button" size="sm" variant="ghost" onClick={() => setDate(e.date)}>
                  Edit<span className="sr-only"> check-in of {formatDay(e.date)}</span>
                </Button>
              </li>
            ))}
          </ul>
        )}
      </section>

      <WellbeingNote className="mt-10" />
    </>
  );
}
