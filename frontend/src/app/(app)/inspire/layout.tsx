import type { ReactNode } from "react";
import { InspireNav } from "@/features/inspire/components/inspire-nav";

export default function InspireLayout({ children }: { children: ReactNode }) {
  return (
    <>
      <InspireNav />
      {children}
    </>
  );
}
