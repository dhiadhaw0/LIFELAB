"use client";

import { Bold, Code, Heading2, Italic, Link2, List, ListOrdered, Quote, type LucideIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import type { FormatAction } from "../markdown-format";

const ACTIONS: { action: FormatAction; label: string; icon: LucideIcon }[] = [
  { action: "heading", label: "Heading", icon: Heading2 },
  { action: "bold", label: "Bold (Ctrl+B)", icon: Bold },
  { action: "italic", label: "Italic (Ctrl+I)", icon: Italic },
  { action: "link", label: "Link (Ctrl+K)", icon: Link2 },
  { action: "quote", label: "Quote", icon: Quote },
  { action: "bullet", label: "Bulleted list", icon: List },
  { action: "numbered", label: "Numbered list", icon: ListOrdered },
  { action: "code", label: "Code", icon: Code },
];

export function EditorToolbar({ onAction, disabled }: { onAction: (a: FormatAction) => void; disabled?: boolean }) {
  return (
    <div role="toolbar" aria-label="Formatting" className="flex flex-wrap gap-0.5 rounded-xl bg-sand/60 p-1">
      {ACTIONS.map(({ action, label, icon: Icon }) => (
        <Button
          key={action}
          type="button"
          variant="ghost"
          size="icon"
          aria-label={label}
          title={label}
          disabled={disabled}
          // keep the caret in the textarea when a toolbar button is pressed
          onMouseDown={(e) => e.preventDefault()}
          onClick={() => onAction(action)}
        >
          <Icon aria-hidden />
        </Button>
      ))}
    </div>
  );
}
