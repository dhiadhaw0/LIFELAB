"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { Pencil, Quote, StickyNote } from "lucide-react";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { ConfirmButton } from "@/components/common/confirm-button";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { SelectField } from "@/components/common/select-field";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { isApiError } from "@/lib/api/errors";
import { useNoteMutations, useNotes } from "../hooks";
import { intOrUndefined, noteSchema, type NoteFormValues } from "../schemas";
import type { Note, NoteInput, NoteType } from "../types";

const FILTERS: { value: NoteType | undefined; label: string }[] = [
  { value: undefined, label: "All" },
  { value: "NOTE", label: "Notes" },
  { value: "QUOTE", label: "Quotations" },
];

function NoteForm({
  initial,
  submitLabel,
  pending,
  error,
  onSubmit,
  onCancel,
}: {
  initial?: Note;
  submitLabel: string;
  pending: boolean;
  error: unknown;
  onSubmit: (input: NoteInput) => void;
  onCancel?: () => void;
}) {
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<NoteFormValues>({
    resolver: zodResolver(noteSchema),
    defaultValues: { type: initial?.type ?? "NOTE", content: initial?.content ?? "", page: initial?.page ? String(initial.page) : "" },
  });

  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={handleSubmit((v) => {
        onSubmit({ type: v.type, content: v.content, page: intOrUndefined(v.page) });
        if (!initial) reset({ type: v.type, content: "", page: "" });
      })}
    >
      {error != null && <FormAlert>{isApiError(error) ? error.message : "Could not save. Please try again."}</FormAlert>}
      <div className="grid gap-3 sm:grid-cols-[10rem_8rem]">
        <SelectField label="Type" {...register("type")}>
          <option value="NOTE">Note</option>
          <option value="QUOTE">Quotation</option>
        </SelectField>
        <TextField label="Page (optional)" inputMode="numeric" autoComplete="off" error={errors.page?.message} {...register("page")} />
      </div>
      <div className="space-y-1.5">
        <Label htmlFor={`note-text-${initial?.id ?? "new"}`}>Text</Label>
        <Textarea
          id={`note-text-${initial?.id ?? "new"}`}
          rows={3}
          aria-invalid={errors.content ? true : undefined}
          {...register("content")}
        />
        {errors.content && <p className="text-xs font-medium text-destructive">{errors.content.message}</p>}
      </div>
      <div className="flex gap-2">
        <Button type="submit" size="sm" disabled={pending}>
          {submitLabel}
        </Button>
        {onCancel && (
          <Button type="button" size="sm" variant="ghost" onClick={onCancel}>
            Cancel
          </Button>
        )}
      </div>
    </form>
  );
}

export function NotesPanel({ bookId }: { bookId: string }) {
  const [filter, setFilter] = useState<NoteType | undefined>(undefined);
  const [editing, setEditing] = useState<string | null>(null);
  const notes = useNotes(bookId, filter);
  const { add, update, remove } = useNoteMutations(bookId);

  return (
    <section aria-label="Notes and quotations" className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="font-heading text-2xl font-semibold">Notes and quotations</h2>
        <div role="tablist" aria-label="Show" className="flex gap-1 rounded-xl bg-sand/70 p-1">
          {FILTERS.map((f) => (
            <button
              key={f.label}
              role="tab"
              type="button"
              aria-selected={filter === f.value}
              onClick={() => setFilter(f.value)}
              className={`rounded-lg px-3 py-1 text-sm font-medium transition ${
                filter === f.value ? "bg-card shadow-soft" : "text-muted-foreground hover:text-foreground"
              }`}
            >
              {f.label}
            </button>
          ))}
        </div>
      </div>

      <div className="rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
        <h3 className="mb-3 text-sm font-medium">Add a note or quotation</h3>
        <NoteForm submitLabel="Add" pending={add.isPending} error={add.error} onSubmit={(input) => add.mutate(input)} />
      </div>

      {notes.isError && <FormAlert>Could not load your notes.</FormAlert>}
      {notes.data && notes.data.length === 0 && (
        <EmptyState
          icon={<StickyNote />}
          title="Nothing saved yet"
          description="Keep a thought, or the lines you want to remember."
        />
      )}
      <ul className="space-y-3">
        {notes.data?.map((n) => (
          <li key={n.id} className="rounded-2xl bg-card p-4 shadow-soft ring-1 ring-border">
            {editing === n.id ? (
              <NoteForm
                initial={n}
                submitLabel="Save"
                pending={update.isPending}
                error={update.error}
                onCancel={() => setEditing(null)}
                onSubmit={(input) => update.mutate({ id: n.id, input }, { onSuccess: () => setEditing(null) })}
              />
            ) : (
              <>
                <div className="flex gap-3">
                  {n.type === "QUOTE" ? (
                    <Quote className="mt-1 size-4 shrink-0 text-terracotta" aria-label="Quotation" />
                  ) : (
                    <StickyNote className="mt-1 size-4 shrink-0 text-muted-foreground" aria-label="Note" />
                  )}
                  <div className="min-w-0 flex-1">
                    {n.type === "QUOTE" ? (
                      <blockquote className="font-heading text-lg leading-snug whitespace-pre-wrap">{n.content}</blockquote>
                    ) : (
                      <p className="text-sm whitespace-pre-wrap">{n.content}</p>
                    )}
                    {n.page && <p className="mt-1 text-xs text-muted-foreground">Page {n.page}</p>}
                  </div>
                </div>
                <div className="mt-2 flex justify-end gap-1">
                  <Button type="button" size="sm" variant="ghost" onClick={() => setEditing(n.id)}>
                    <Pencil aria-hidden /> Edit
                  </Button>
                  <ConfirmButton size="sm" label="Delete" onConfirm={() => remove.mutate(n.id)} disabled={remove.isPending} />
                </div>
              </>
            )}
          </li>
        ))}
      </ul>
    </section>
  );
}
