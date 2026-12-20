import type { ReactNode } from "react";

export function AuthCard({ title, description, children, footer }: {
  title: string;
  description?: string;
  children: ReactNode;
  footer?: ReactNode;
}) {
  return (
    <div className="rounded-3xl bg-card p-7 shadow-soft ring-1 ring-border sm:p-9">
      <h1 className="font-heading text-3xl font-semibold">{title}</h1>
      {description && <p className="mt-2 text-sm text-muted-foreground">{description}</p>}
      <div className="mt-7">{children}</div>
      {footer && <div className="mt-7 border-t border-border pt-5 text-center text-sm text-muted-foreground">{footer}</div>}
    </div>
  );
}
