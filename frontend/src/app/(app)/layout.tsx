import type { ReactNode } from "react";
import { AppShell } from "@/components/layout/app-shell";

// Phase 1b adds the authentication guard here (redirect to /login without a valid session).
export default function AppLayout({ children }: { children: ReactNode }) {
  return <AppShell>{children}</AppShell>;
}
