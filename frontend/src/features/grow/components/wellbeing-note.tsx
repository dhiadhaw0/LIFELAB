import { Lock } from "lucide-react";

/** Said once, plainly, wherever feelings are recorded: what this is, who can see it, and what it is not. */
export function WellbeingNote({ className = "" }: { className?: string }) {
  return (
    <aside aria-label="About these tools" className={`flex gap-3 rounded-2xl bg-sand/60 p-4 text-xs leading-relaxed text-muted-foreground ${className}`}>
      <Lock className="mt-0.5 size-4 shrink-0 text-terracotta" aria-hidden />
      <p>
        Everything in Grow is private: only you can see it. These tools are for personal reflection and general well-being. They are not
        medical advice and cannot diagnose or treat anything. If you are struggling, please talk to a health professional or someone you trust.
      </p>
    </aside>
  );
}
