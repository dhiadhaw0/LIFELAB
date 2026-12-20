import { CircleAlert, CircleCheck, LoaderCircle, PencilLine } from "lucide-react";
import type { SaveState } from "../use-autosave";

const COPY: Record<SaveState, { icon: React.ReactNode; text: string }> = {
  saved: { icon: <CircleCheck aria-hidden />, text: "All changes saved" },
  dirty: { icon: <PencilLine aria-hidden />, text: "Unsaved changes" },
  saving: { icon: <LoaderCircle aria-hidden className="animate-spin" />, text: "Saving…" },
  error: { icon: <CircleAlert aria-hidden />, text: "Could not save. We will try again when you keep writing." },
  conflict: { icon: <CircleAlert aria-hidden />, text: "Changed in another tab. Reload to continue." },
};

/** Polite live region so assistive tech hears save results without being interrupted. */
export function SaveIndicator({ state }: { state: SaveState }) {
  const { icon, text } = COPY[state];
  const bad = state === "error" || state === "conflict";
  return (
    <p
      role="status"
      aria-live="polite"
      className={`flex items-center gap-1.5 text-xs [&_svg]:size-3.5 ${bad ? "font-medium text-destructive" : "text-muted-foreground"}`}
    >
      {icon}
      {text}
    </p>
  );
}
