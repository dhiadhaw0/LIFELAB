"use client";

import { useState } from "react";
import { ConfirmButton } from "@/components/common/confirm-button";
import { FormAlert } from "@/components/common/form-alert";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { isApiError } from "@/lib/api/errors";
import { useMoodMutations } from "../hooks";
import { ENERGY_LABEL, MOOD_LABEL, type MoodEntry } from "../types";

/** A 1 to 5 scale as a radio group. Choosing the selected value again clears it, so an optional answer can be taken back. */
export function Scale({
  label,
  value,
  labels,
  onChange,
  clearable,
}: {
  label: string;
  value: number | undefined;
  labels: Record<number, string>;
  onChange: (v: number | undefined) => void;
  clearable?: boolean;
}) {
  return (
    <div role="radiogroup" aria-label={label} className="grid grid-cols-5 gap-1.5">
      {[1, 2, 3, 4, 5].map((n) => {
        const selected = value === n;
        return (
          <button
            key={n}
            type="button"
            role="radio"
            aria-checked={selected}
            onClick={() => onChange(selected && clearable ? undefined : n)}
            className={`flex flex-col items-center gap-0.5 rounded-xl px-1 py-2 text-xs transition focus-visible:ring-3 focus-visible:ring-ring/50 focus-visible:outline-none ${
              selected ? "bg-terracotta text-primary-foreground shadow-soft" : "bg-sand/70 text-foreground hover:bg-sand"
            }`}
          >
            <span className="text-base font-semibold tabular-nums">{n}</span>
            <span>{labels[n]}</span>
          </button>
        );
      })}
    </div>
  );
}

/**
 * The check-in of one day: how it feels, optionally the energy and a private note. Saving again replaces the day's
 * check-in. Nothing is inferred from it and no answer is wrong.
 */
export function MoodCheckIn({ date, existing, onSaved }: { date: string; existing?: MoodEntry; onSaved?: () => void }) {
  const { save, remove } = useMoodMutations();
  const [mood, setMood] = useState<number | undefined>(existing?.mood);
  const [energy, setEnergy] = useState<number | undefined>(existing?.energy);
  const [note, setNote] = useState(existing?.note ?? "");
  const [touched, setTouched] = useState(false);
  const missing = touched && mood === undefined;

  return (
    <form
      className="space-y-4"
      noValidate
      onSubmit={(e) => {
        e.preventDefault();
        setTouched(true);
        if (mood === undefined) return;
        save.mutate({ date, input: { mood, energy, note: note.trim() || undefined } }, { onSuccess: () => onSaved?.() });
      }}
    >
      {save.isError && <FormAlert>{isApiError(save.error) ? save.error.message : "Could not save your check-in. Please try again."}</FormAlert>}
      {remove.isError && <FormAlert>Could not remove that check-in. Please try again.</FormAlert>}

      <div className="space-y-2">
        <p className="text-sm leading-none font-medium">How does the day feel?</p>
        <Scale label="Mood" value={mood} labels={MOOD_LABEL} onChange={setMood} />
        {missing && <p className="text-xs font-medium text-destructive">Choose how the day feels.</p>}
      </div>

      <div className="space-y-2">
        <p className="text-sm leading-none font-medium">
          Energy <span className="font-normal text-muted-foreground">(optional)</span>
        </p>
        <Scale label="Energy" value={energy} labels={ENERGY_LABEL} onChange={setEnergy} clearable />
      </div>

      <div className="space-y-1.5">
        <Label htmlFor={`mood-note-${date}`}>A note (optional)</Label>
        <Textarea
          id={`mood-note-${date}`}
          rows={3}
          maxLength={2000}
          value={note}
          placeholder="Anything worth remembering about today?"
          onChange={(e) => setNote(e.target.value)}
        />
      </div>

      <div className="flex flex-wrap items-center gap-2">
        <Button type="submit" disabled={save.isPending}>
          {save.isPending ? "Saving…" : existing ? "Update check-in" : "Save check-in"}
        </Button>
        {existing && (
          <ConfirmButton label="Remove" confirmLabel="Yes, remove this check-in" disabled={remove.isPending} onConfirm={() => remove.mutate(date)} />
        )}
        {save.isSuccess && !save.isPending && <span role="status" className="text-sm text-muted-foreground">Saved.</span>}
      </div>
    </form>
  );
}
