"use client";

import { Trash2 } from "lucide-react";
import { useState } from "react";
import { Button } from "@/components/ui/button";

/** Two-step destructive action: the first click asks, the second one does it. */
export function ConfirmButton({
  label,
  confirmLabel = "Yes, delete",
  onConfirm,
  disabled,
  size,
}: {
  label: string;
  confirmLabel?: string;
  onConfirm: () => void;
  disabled?: boolean;
  size?: "sm" | "default";
}) {
  const [asking, setAsking] = useState(false);
  if (!asking) {
    return (
      <Button type="button" variant="ghost" size={size} disabled={disabled} onClick={() => setAsking(true)} className="text-destructive hover:text-destructive">
        <Trash2 aria-hidden /> {label}
      </Button>
    );
  }
  return (
    <span className="inline-flex items-center gap-1.5" role="group" aria-label="Confirm">
      <Button type="button" variant="destructive" size={size} disabled={disabled} onClick={onConfirm}>
        {confirmLabel}
      </Button>
      <Button type="button" variant="ghost" size={size} onClick={() => setAsking(false)}>
        Cancel
      </Button>
    </span>
  );
}
