"use client";

import { Star } from "lucide-react";

const STARS = [1, 2, 3, 4, 5];

/** Read-only rating: one labelled image instead of five unlabelled icons. */
export function RatingDisplay({ value }: { value: number | undefined }) {
  if (!value) return null;
  return (
    <span role="img" aria-label={`Rated ${value} out of 5`} className="inline-flex gap-0.5 text-terracotta">
      {STARS.map((n) => (
        <Star key={n} className={`size-3.5 ${n <= value ? "fill-current" : "opacity-30"}`} aria-hidden />
      ))}
    </span>
  );
}

/**
 * Editable rating as a radio group. Choosing the star that is already selected clears the rating,
 * so a rating can be taken back without a separate control.
 */
export function StarRating({
  value,
  onChange,
  disabled,
  label = "Your rating",
}: {
  value: number | undefined;
  onChange: (value: number | undefined) => void;
  disabled?: boolean;
  label?: string;
}) {
  return (
    <div role="radiogroup" aria-label={label} className="inline-flex gap-1">
      {STARS.map((n) => {
        const selected = value === n;
        return (
          <button
            key={n}
            type="button"
            role="radio"
            aria-checked={selected}
            aria-label={`${n} ${n === 1 ? "star" : "stars"}`}
            disabled={disabled}
            onClick={() => onChange(selected ? undefined : n)}
            className="rounded-md p-1 text-terracotta transition hover:scale-110 focus-visible:ring-3 focus-visible:ring-ring/50 focus-visible:outline-none disabled:opacity-50"
          >
            <Star className={`size-6 ${value !== undefined && n <= value ? "fill-current" : "opacity-40"}`} aria-hidden />
          </button>
        );
      })}
    </div>
  );
}
