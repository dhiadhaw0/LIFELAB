import { CircleAlert, CircleCheck } from "lucide-react";
import type { ReactNode } from "react";

export function FormAlert({ tone = "error", children }: { tone?: "error" | "success"; children: ReactNode }) {
  const Icon = tone === "error" ? CircleAlert : CircleCheck;
  return (
    <div
      role={tone === "error" ? "alert" : "status"}
      className={
        tone === "error"
          ? "flex gap-2.5 rounded-xl bg-destructive/10 px-3.5 py-3 text-sm text-destructive"
          : "flex gap-2.5 rounded-xl bg-sand px-3.5 py-3 text-sm text-foreground"
      }
    >
      <Icon className="mt-0.5 size-4 shrink-0" aria-hidden />
      <div>{children}</div>
    </div>
  );
}
