"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { BookHeart, ChevronLeft, ChevronRight, Pencil, Plus, Search } from "lucide-react";
import { useSearchParams } from "next/navigation";
import { useState } from "react";
import { useForm, useWatch } from "react-hook-form";
import { ConfirmButton } from "@/components/common/confirm-button";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { SelectField } from "@/components/common/select-field";
import { TextField } from "@/components/common/text-field";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { Textarea } from "@/components/ui/textarea";
import { isApiError } from "@/lib/api/errors";
import { useDebouncedValue } from "@/lib/use-debounced-value";
import { toJournalInput } from "../api";
import { formatMinutes, localToday, relativeDay } from "../format";
import { useJournal, useJournalMutations } from "../hooks";
import { blankToUndefined, journalSchema, minutesOrUndefined, TEXT_MAX, type JournalFormValues } from "../schemas";
import { JOURNAL_KIND_HINT, JOURNAL_KIND_LABEL, type JournalEntry, type JournalKind } from "../types";
import { WellbeingNote } from "./wellbeing-note";

const PAGE_SIZE = 10;
const KINDS = Object.keys(JOURNAL_KIND_LABEL) as JournalKind[];
const TABS: { value: JournalKind | ""; label: string }[] = [
  { value: "", label: "All" },
  { value: "REFLECTION", label: "Reflections" },
  { value: "GRATITUDE", label: "Gratitude" },
  { value: "ACHIEVEMENT", label: "Achievements" },
  { value: "ACTIVITY", label: "Activities" },
];

function messageFor(error: unknown): string {
  if (isApiError(error)) {
    if (error.status === 409) return "This entry was changed somewhere else. Reload the page to see the latest version.";
    return error.message;
  }
  return "Something went wrong. Please try again.";
}

/** Write or edit an entry. */
function JournalForm({ entry, initialKind, onDone }: { entry?: JournalEntry; initialKind?: JournalKind; onDone: () => void }) {
  const { create, update } = useJournalMutations();
  const mutation = entry ? update : create;
  const {
    register,
    handleSubmit,
    control,
    reset,
    formState: { errors },
  } = useForm<JournalFormValues>({
    resolver: zodResolver(journalSchema),
    defaultValues: {
      kind: entry?.kind ?? initialKind ?? "REFLECTION",
      title: entry?.title ?? "",
      content: entry?.content ?? "",
      entryDate: entry?.entryDate ?? localToday(),
      minutes: entry?.minutes !== undefined ? String(entry.minutes) : "",
    },
  });
  const kind = useWatch({ control, name: "kind" });

  return (
    <form
      noValidate
      className="space-y-5"
      onSubmit={handleSubmit((v) => {
        const fields = {
          kind: v.kind,
          title: blankToUndefined(v.title),
          content: v.content,
          entryDate: v.entryDate,
          minutes: v.kind === "ACTIVITY" ? minutesOrUndefined(v.minutes) : undefined,
        };
        if (entry) {
          update.mutate({ id: entry.id, input: toJournalInput(entry, fields) }, { onSuccess: onDone });
        } else {
          create.mutate(fields, {
            onSuccess: () => {
              reset({ kind: v.kind, title: "", content: "", entryDate: localToday(), minutes: "" });
              onDone();
            },
          });
        }
      })}
    >
      {mutation.isError && <FormAlert>{messageFor(mutation.error)}</FormAlert>}
      <div className="grid gap-5 sm:grid-cols-2">
        <SelectField label="Kind" {...register("kind")}>
          {KINDS.map((k) => (
            <option key={k} value={k}>
              {JOURNAL_KIND_LABEL[k]}
            </option>
          ))}
        </SelectField>
        <TextField label="Day" type="date" max={localToday()} error={errors.entryDate?.message} {...register("entryDate")} />
        <p className="text-xs text-muted-foreground sm:col-span-2">{JOURNAL_KIND_HINT[kind]}</p>
        <div className="sm:col-span-2">
          <TextField label="Title (optional)" autoComplete="off" error={errors.title?.message} {...register("title")} />
        </div>
        <div className="space-y-1.5 sm:col-span-2">
          <Label htmlFor={`entry-content-${entry?.id ?? "new"}`}>Entry</Label>
          <Textarea
            id={`entry-content-${entry?.id ?? "new"}`}
            rows={5}
            maxLength={TEXT_MAX}
            aria-invalid={errors.content ? true : undefined}
            {...register("content")}
          />
          {errors.content && <p className="text-xs font-medium text-destructive">{errors.content.message}</p>}
        </div>
        {kind === "ACTIVITY" && (
          <TextField label="Time spent (minutes, optional)" inputMode="numeric" autoComplete="off" error={errors.minutes?.message} {...register("minutes")} />
        )}
      </div>
      <div className="flex flex-wrap gap-2">
        <Button type="submit" disabled={mutation.isPending}>
          {mutation.isPending ? "Saving…" : entry ? "Save changes" : "Save entry"}
        </Button>
        <Button type="button" variant="ghost" onClick={onDone}>
          Cancel
        </Button>
      </div>
    </form>
  );
}

function EntryCard({ entry, today }: { entry: JournalEntry; today: string }) {
  const { remove } = useJournalMutations();
  const [editing, setEditing] = useState(false);

  if (editing) {
    return (
      <li className="rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
        <JournalForm entry={entry} onDone={() => setEditing(false)} />
      </li>
    );
  }

  return (
    <li className="space-y-3 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
      <div className="flex flex-wrap items-center gap-2 text-sm text-muted-foreground">
        <Badge variant="outline" className="font-normal">
          {JOURNAL_KIND_LABEL[entry.kind]}
        </Badge>
        <time dateTime={entry.entryDate}>{relativeDay(entry.entryDate, today)}</time>
        {entry.minutes !== undefined && <span>{formatMinutes(entry.minutes)}</span>}
      </div>
      {entry.title && <h3 className="font-heading text-lg font-semibold">{entry.title}</h3>}
      <p className="max-w-prose whitespace-pre-line">{entry.content}</p>
      {remove.isError && <FormAlert>{messageFor(remove.error)}</FormAlert>}
      <div className="flex flex-wrap gap-1">
        <Button type="button" size="sm" variant="ghost" onClick={() => setEditing(true)}>
          <Pencil aria-hidden /> Edit
        </Button>
        <ConfirmButton size="sm" label="Delete" confirmLabel="Yes, delete this entry" disabled={remove.isPending} onConfirm={() => remove.mutate(entry.id)} />
      </div>
    </li>
  );
}

export function JournalPage() {
  const params = useSearchParams();
  const requested = params.get("new");
  const startKind = KINDS.find((k) => k === requested);
  const [composing, setComposing] = useState(Boolean(startKind));
  const [kind, setKind] = useState<JournalKind | "">("");
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const q = useDebouncedValue(search.trim(), 300);
  const today = localToday();

  const journal = useJournal({ kind: kind || undefined, q: q || undefined, page, size: PAGE_SIZE });
  const data = journal.data;
  const filtering = Boolean(kind || q);

  return (
    <>
      <PageHeader
        eyebrow="Grow"
        title="Journal"
        description="Reflections, things you are grateful for, what you did today and what you are learning. Private, always."
        action={
          !composing && (
            <Button type="button" onClick={() => setComposing(true)}>
              <Plus aria-hidden /> New entry
            </Button>
          )
        }
      />

      {composing && (
        <section aria-label="New entry" className="mb-8 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
          <h2 className="mb-4 font-heading text-xl font-semibold">New entry</h2>
          <JournalForm initialKind={startKind} onDone={() => setComposing(false)} />
        </section>
      )}

      <div role="tablist" aria-label="Kind of entry" className="mb-5 flex gap-1 overflow-x-auto rounded-xl bg-sand/70 p-1 sm:w-fit">
        {TABS.map((t) => (
          <button
            key={t.label}
            role="tab"
            type="button"
            aria-selected={kind === t.value}
            onClick={() => {
              setKind(t.value);
              setPage(0);
            }}
            className={`flex-1 rounded-lg px-4 py-1.5 text-sm font-medium whitespace-nowrap transition sm:flex-none ${
              kind === t.value ? "bg-card shadow-soft" : "text-muted-foreground hover:text-foreground"
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      <div className="mb-8 max-w-sm space-y-1.5">
        <Label htmlFor="search-journal">Search</Label>
        <div className="relative">
          <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden />
          <Input
            id="search-journal"
            type="search"
            value={search}
            placeholder="Title or words in an entry"
            onChange={(e) => {
              setSearch(e.target.value);
              setPage(0);
            }}
            className="h-10 pl-9"
          />
        </div>
      </div>

      {journal.isPending && <Skeleton className="h-40 rounded-3xl" aria-busy="true" aria-label="Loading your entries" />}
      {journal.isError && <FormAlert>Could not load your entries. Please try again.</FormAlert>}

      {data && data.items.length === 0 && (
        <EmptyState
          icon={<BookHeart />}
          title={filtering ? "No entry matches" : "Your journal is empty"}
          description={filtering ? "Try another kind or other words." : "A few honest lines are enough. Nobody else will read them."}
        />
      )}

      {data && data.items.length > 0 && (
        <div className={journal.isPlaceholderData ? "opacity-60 transition-opacity" : "transition-opacity"}>
          <ul className="space-y-4" aria-label="Entries">
            {data.items.map((e) => (
              <EntryCard key={e.id} entry={e} today={today} />
            ))}
          </ul>
          {data.totalPages > 1 && (
            <nav aria-label="Pages" className="mt-6 flex items-center justify-between text-sm">
              <Button variant="ghost" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                <ChevronLeft aria-hidden /> Previous
              </Button>
              <span className="text-muted-foreground">
                Page {data.page + 1} of {data.totalPages}
              </span>
              <Button variant="ghost" disabled={data.last} onClick={() => setPage((p) => p + 1)}>
                Next <ChevronRight aria-hidden />
              </Button>
            </nav>
          )}
        </div>
      )}

      <WellbeingNote className="mt-10" />
    </>
  );
}
