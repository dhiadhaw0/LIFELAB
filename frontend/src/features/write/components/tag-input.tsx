"use client";

import { X } from "lucide-react";
import { useId, useState, type KeyboardEvent } from "react";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";

export const MAX_TAGS = 5;
const TAG_PATTERN = /^[\p{L}\p{N}][\p{L}\p{N}-]{0,29}$/u;

/** Mirrors the server's normalisation: trimmed, lower-case, spaces become hyphens. */
export function normalizeTag(raw: string): string {
  return raw.trim().toLowerCase().replace(/\s+/g, "-");
}

export function TagInput({
  tags,
  onChange,
  suggestions = [],
  disabled,
}: {
  tags: string[];
  onChange: (tags: string[]) => void;
  suggestions?: string[];
  disabled?: boolean;
}) {
  const id = useId();
  const [value, setValue] = useState("");
  const [error, setError] = useState<string | null>(null);

  function commit() {
    const tag = normalizeTag(value);
    if (!tag) return;
    if (!TAG_PATTERN.test(tag)) {
      setError("Use letters, numbers and hyphens, up to 30 characters.");
      return;
    }
    if (tags.includes(tag)) {
      setValue("");
      setError(null);
      return;
    }
    if (tags.length >= MAX_TAGS) {
      setError(`You can add up to ${MAX_TAGS} tags.`);
      return;
    }
    onChange([...tags, tag]);
    setValue("");
    setError(null);
  }

  function onKeyDown(e: KeyboardEvent<HTMLInputElement>) {
    if (e.key === "Enter" || e.key === ",") {
      e.preventDefault(); // Enter must not submit or save the surrounding form
      commit();
    } else if (e.key === "Backspace" && value === "" && tags.length > 0) {
      onChange(tags.slice(0, -1));
    }
  }

  return (
    <div className="space-y-2">
      <Label htmlFor={id}>Tags</Label>
      {tags.length > 0 && (
        <ul className="flex flex-wrap gap-1.5" aria-label="Current tags">
          {tags.map((t) => (
            <li key={t} className="inline-flex items-center gap-1 rounded-full bg-sand py-1 pr-1 pl-3 text-xs">
              {t}
              <button
                type="button"
                aria-label={`Remove tag ${t}`}
                disabled={disabled}
                onClick={() => onChange(tags.filter((x) => x !== t))}
                className="grid size-5 place-items-center rounded-full hover:bg-background"
              >
                <X className="size-3" aria-hidden />
              </button>
            </li>
          ))}
        </ul>
      )}
      <Input
        id={id}
        value={value}
        disabled={disabled || tags.length >= MAX_TAGS}
        placeholder={tags.length >= MAX_TAGS ? "Tag limit reached" : "Type a tag and press Enter"}
        list={`${id}-suggestions`}
        aria-describedby={error ? `${id}-error` : undefined}
        aria-invalid={error ? true : undefined}
        onChange={(e) => setValue(e.target.value)}
        onKeyDown={onKeyDown}
        onBlur={commit}
        className="h-10"
      />
      <datalist id={`${id}-suggestions`}>
        {suggestions.filter((s) => !tags.includes(s)).map((s) => <option key={s} value={s} />)}
      </datalist>
      {error && (
        <p id={`${id}-error`} className="text-xs font-medium text-destructive">
          {error}
        </p>
      )}
    </div>
  );
}
